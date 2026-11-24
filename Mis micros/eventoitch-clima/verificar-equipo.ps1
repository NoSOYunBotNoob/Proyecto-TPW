param([switch]$ComprobarHttp)
$ErrorActionPreference = 'Stop'
$taskProblemas = [Collections.Generic.List[string]]::new()
$taskAjustes = @{}
$taskEnv = Join-Path $PSScriptRoot '.env'
if (Test-Path -LiteralPath $taskEnv) {
    foreach ($taskLinea in Get-Content -LiteralPath $taskEnv) {
        if ($taskLinea -match '^\s*([^#!\s][^=]*?)\s*=(.*)$') {
            $taskAjustes[$Matches[1].Trim()] = $Matches[2].Trim()
        }
    }
}
function Ajuste([string]$Nombre, [string]$Defecto = '') {
    $taskValor = [Environment]::GetEnvironmentVariable($Nombre)
    if ($null -ne $taskValor) { return $taskValor }
    if ($taskAjustes.ContainsKey($Nombre)) { return $taskAjustes[$Nombre] }
    return $Defecto
}
function Requerido([string]$Nombre, [int]$Minimo = 1) {
    $taskValor = Ajuste $Nombre
    if ($taskValor.Length -lt $Minimo -or $taskValor -match 'IP_LAN_|IP_MYSQL|NOMBRE_BASE|credencial-privada|cambiar-aqui') {
        $taskProblemas.Add("Completar $Nombre en .env o en las variables del proceso (minimo $Minimo caracteres).")
    }
}
$taskProps = Get-Content -Raw -LiteralPath (Join-Path $PSScriptRoot 'src/main/resources/application.properties')
$taskPom = [xml](Get-Content -Raw -LiteralPath (Join-Path $PSScriptRoot 'pom.xml'))
$taskJavaMinimo = [int]$taskPom.project.properties.'java.version'
$taskJava = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { (Get-Command java -ErrorAction SilentlyContinue).Source }
if (!$taskJava -or !(Test-Path -LiteralPath $taskJava)) { $taskProblemas.Add('Instalar Java y configurar JAVA_HOME.') }
else {
    $taskVersion = (& $taskJava -version 2>&1 | ForEach-Object { $_.ToString() }) -join ' '
    if ($taskVersion -notmatch 'version\s+"(\d+)' -or [int]$Matches[1] -lt $taskJavaMinimo) {
        $taskProblemas.Add("Este proyecto requiere JDK $taskJavaMinimo o superior; revisar JAVA_HOME.")
    }
}
$taskEsEureka = $taskProps -notmatch '(?m)^auth.client-id='
$taskId = if ($taskEsEureka) { 'eureka' } else { [regex]::Match($taskProps,'(?m)^auth.client-id=([^\r\n]+)').Groups[1].Value.Trim() }
if ($taskProps -match '(?m)^spring.datasource.url=') {
    Requerido 'DB_URL'
    Requerido 'DB_USERNAME'
    if (!(Ajuste 'DB_URL').StartsWith('jdbc:mysql://')) { $taskProblemas.Add('DB_URL debe apuntar a la base MySQL propia con jdbc:mysql://...') }
    if (!$taskAjustes.ContainsKey('DB_PASSWORD') -and $null -eq [Environment]::GetEnvironmentVariable('DB_PASSWORD')) {
        $taskProblemas.Add('Definir DB_PASSWORD; puede estar vacia si la base propia lo permite.')
    }
}
if (!$taskEsEureka -and $taskId -ne 'autenticacion') { Requerido 'AUTH_CLIENT_SECRET' 32 }
if ($taskId -eq 'autenticacion') {
    foreach ($taskMatch in [regex]::Matches($taskProps,'(?m)^auth.services\.([a-z]+)\.secret=')) {
        Requerido ('AUTH_' + $taskMatch.Groups[1].Value.ToUpperInvariant() + '_SECRET') 32
    }
}
foreach ($taskNombre in @('INSTANCE_HOST','EUREKA_HOST')) {
    if ((Ajuste $taskNombre 'localhost') -match 'IP_LAN_|IP_DE_') { $taskProblemas.Add("Sustituir el ejemplo de $taskNombre por una IP real.") }
}
if ($taskProblemas.Count) {
    $taskProblemas | ForEach-Object { Write-Output "PENDIENTE: $_" }
    throw 'Configuracion incompleta. No se mostraron contrasenas ni secretos.'
}
Write-Output "Configuracion local completa: $taskId. JDK compatible y variables presentes."
Write-Output 'Esto no comprueba el esquema MySQL ni el rol del usuario de Postman.'
if (!$ComprobarHttp) { return }
$taskPort = Ajuste 'SERVER_PORT' ([regex]::Match($taskProps,'(?m)^server.port=\$\{SERVER_PORT:(\d+)\}').Groups[1].Value)
$taskLocal = 'http://' + (Ajuste 'INSTANCE_HOST' 'localhost') + ':' + $taskPort
$taskRegistro = Ajuste 'EUREKA_URL' ('http://' + (Ajuste 'EUREKA_HOST' 'localhost') + ':' + (Ajuste 'EUREKA_PORT' '9099') + '/eureka/')
try {
    $taskSalud = Invoke-RestMethod -Uri ($taskLocal + '/actuator/health') -TimeoutSec 15
    if ($taskSalud.status -ne 'UP') { throw 'Salud diferente de UP' }
    Write-Output 'APROBADO: salud del microservicio.'
    $taskApps = Invoke-RestMethod -Uri ($taskRegistro.TrimEnd('/') + '/apps') -Headers @{Accept='application/json'} -TimeoutSec 15
    Write-Output 'APROBADO: conexion con el registro Eureka.'
    if (!$taskEsEureka -and $taskId -ne 'autenticacion') {
        $taskAuth = Ajuste 'AUTH_BASE_URL'
        if (!$taskAuth) {
            $taskApp = @($taskApps.applications.application) | Where-Object name -eq 'EVENTOITCH-AUTENTICACION'
            $taskInstancia = @($taskApp.instance) | Where-Object status -eq 'UP' | Select-Object -First 1
            if (!$taskInstancia) { throw 'Autenticacion no registrada como UP' }
            $taskAuth = 'http://' + $taskInstancia.hostName + ':' + $taskInstancia.port.'$'
        }
        $taskBasic = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($taskId + ':' + (Ajuste 'AUTH_CLIENT_SECRET')))
        $taskTokenUrl = Ajuste 'AUTH_TOKEN_URL' ($taskAuth.TrimEnd('/') + '/api/autenticaciones/servicios/token')
        $taskRespuesta = Invoke-RestMethod -Method Post -Uri $taskTokenUrl -ContentType 'application/x-www-form-urlencoded' -Body 'grant_type=client_credentials' -Headers @{Authorization=('Basic ' + $taskBasic)} -TimeoutSec 15
        if (!$taskRespuesta.access_token) { throw 'Respuesta de identidad incompleta' }
        Write-Output 'APROBADO: Autenticacion acepta la identidad privada del backend.'
    }
} catch {
    throw 'Fallo la comprobacion HTTP. Revisar procesos, IP, puertos, registro Eureka y correspondencia de secretos. No se mostraron valores privados.'
}
