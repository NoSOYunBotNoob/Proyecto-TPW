param([string]$WorkspaceRoot = (Split-Path -Parent $PSScriptRoot))
$ErrorActionPreference = 'Stop'
$javaPath = (Get-Command java -ErrorAction Stop).Source
$h2Jar = Get-ChildItem -LiteralPath (Join-Path $env:USERPROFILE '.m2\repository\com\h2database\h2') -Recurse -Filter 'h2-*.jar' | Sort-Object FullName -Descending | Select-Object -First 1
if (-not $h2Jar) { throw 'Ejecute mvnw verify en soporte para descargar H2 de pruebas' }
$testLogs = Join-Path $env:TEMP ('eventoitch-integracion-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $testLogs | Out-Null
$processes = [System.Collections.Generic.List[System.Diagnostics.Process]]::new()
$http = [Net.Http.HttpClient]::new()
$http.Timeout = [TimeSpan]::FromSeconds(10)
$script:checks = 0
$baseSoporte='http://localhost:19094'
$baseInscripciones='http://localhost:19091'
$baseAgenda='http://localhost:19092'
$baseQr='http://localhost:19093'

function Request([string]$baseUrl,[string]$method,[string]$route,$body) {
    $message=[Net.Http.HttpRequestMessage]::new([Net.Http.HttpMethod]::new($method),$baseUrl+$route)
    if($null -ne $body) {
        $message.Content=[Net.Http.StringContent]::new(($body | ConvertTo-Json -Depth 10 -Compress),[Text.Encoding]::UTF8,'application/json')
    }
    $response=$null
    try {
        $response=$http.SendAsync($message).GetAwaiter().GetResult()
        $raw=$response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        $data=if([string]::IsNullOrWhiteSpace($raw)){$null}else{$raw | ConvertFrom-Json}
        return [pscustomobject]@{Status=[int]$response.StatusCode;Data=$data}
    } finally { if($response){$response.Dispose()}; $message.Dispose() }
}
function Expect([string]$label,[string]$baseUrl,[string]$method,[string]$route,$body,[int]$status) {
    $result=Request $baseUrl $method $route $body
    if($result.Status -ne $status){throw "$label devolvio HTTP $($result.Status); esperado $status"}
    $script:checks++
    Write-Host "[OK] $label ($status)"
    return $result.Data
}
function WaitReady([string]$url,[string]$route) {
    $deadline=[DateTime]::UtcNow.AddSeconds(100)
    while([DateTime]::UtcNow -lt $deadline) {
        try { if((Request $url 'GET' $route $null).Status -eq 200){return} } catch {}
        Start-Sleep -Milliseconds 700
    }
    throw "No arranco $url; consultar logs en $testLogs"
}
function StartService([string]$project,[string]$jar,[int]$port,[string]$db,[string[]]$extra) {
    $jarPath=(Resolve-Path -LiteralPath (Join-Path $WorkspaceRoot "$project\target\$jar")).Path
    $launchArgs=@(('-Dloader.path='+$h2Jar.FullName),'-cp',$jarPath,'org.springframework.boot.loader.launch.PropertiesLauncher',
        "--server.port=$port","--spring.datasource.url=jdbc:h2:mem:$db;MODE=MySQL",
        '--spring.datasource.driver-class-name=org.h2.Driver','--spring.datasource.username=sa',
        '--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=create-drop',
        '--eureka.client.enabled=false','--spring.jpa.show-sql=false')+$extra
    $p=Start-Process -FilePath $javaPath -ArgumentList $launchArgs -WorkingDirectory (Join-Path $WorkspaceRoot $project) -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $testLogs "$project.out.log") -RedirectStandardError (Join-Path $testLogs "$project.err.log")
    $processes.Add($p)
    return $p
}
try {
    foreach($port in 19091..19094) {
        $listener=[Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,$port)
        try {$listener.Start()} finally {$listener.Stop()}
    }
    $supportProcess=StartService 'eventoitchSoporte' 'soporte-0.0.1-SNAPSHOT.jar' 19094 'soporte' @("--INSCRIPCIONES_URL=$baseInscripciones","--AGENDA_URL=$baseAgenda")
    $null=StartService 'eventoitchInscripciones' 'incripciones-0.0.1-SNAPSHOT.jar' 19091 'inscripciones' @(
        '--spring.profiles.active=soporte',"--SOPORTE_URL=$baseSoporte")
    $agendaProcess=StartService 'eventoitchAgenda' 'agenda-0.0.1-SNAPSHOT.jar' 19092 'agenda' @(
        '--spring.profiles.active=soporte',"--SOPORTE_URL=$baseSoporte","--QR_URL=$baseQr",'--QR_INTERVALO_MS=500')
    $qrProcess=StartService 'eventoitchQr' 'qr-0.0.1-SNAPSHOT.jar' 19093 'qr' @(
        '--spring.profiles.active=soporte',"--INSCRIPCIONES_URL=$baseInscripciones","--AGENDA_URL=$baseAgenda","--SOPORTE_URL=$baseSoporte")
    WaitReady $baseSoporte '/api/eventos/1'
    WaitReady $baseInscripciones '/api/inscripciones'
    WaitReady $baseAgenda '/api/agenda'
    WaitReady $baseQr '/api/qr'
    $null=Expect 'Contrato Eventos' $baseSoporte 'GET' '/api/eventos/1' $null 200
    $null=Expect 'Contrato Usuarios' $baseSoporte 'GET' '/api/usuarios/2' $null 200
    $space=Expect 'Contrato Espacios' $baseSoporte 'GET' '/api/espacios/3' $null 200
    if($space.capacidad -ne 2){throw 'Capacidad de la semilla distinta de 2'}
    $inscripcion=Expect 'Inscripcion real mediante Feign' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=1;estudianteId=2} 201
    $segunda=Expect 'Segundo cupo disponible' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=1;estudianteId=3} 201
    $espera31=Expect 'Sin cupo entra en lista de espera' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=1;estudianteId=4} 201
    $espera32=Expect 'Siguiente alumno conserva orden de espera' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=1;estudianteId=20} 201
    if($espera31.estado -ne 'EN_LISTA_ESPERA' -or $espera31.posicionEspera -ne 1 -or $espera32.posicionEspera -ne 2){throw 'Orden inicial de cola incorrecto'}
    $filtradas=Expect 'Buscar inscripciones por estudiante evento y estado' $baseInscripciones 'GET' '/api/inscripciones?eventoId=1&estudianteId=4&estado=EN_LISTA_ESPERA' $null 200
    if(@($filtradas).Count -ne 1){throw 'Filtros de inscripciones incorrectos'}
    $null=Expect 'Rol docente rechazado' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=6;estudianteId=5} 422
    $null=Expect 'Evento inactivo' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=2;estudianteId=1} 409
    $null=Expect 'Espacio en mantenimiento' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=3;estudianteId=1} 409
    $null=Expect 'Usuario inexistente' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=6;estudianteId=999} 422

    try{$zona=[TimeZoneInfo]::FindSystemTimeZoneById('America/Mexico_City')}catch{$zona=[TimeZoneInfo]::FindSystemTimeZoneById('Central Standard Time (Mexico)')}
    $hoy=[TimeZoneInfo]::ConvertTimeFromUtc([DateTime]::UtcNow,$zona).Date
    $dia=$hoy.ToString('yyyy-MM-dd');$fin=$hoy.AddDays(4).ToString('yyyy-MM-dd')
    $cuarto=$hoy.AddDays(3).ToString('yyyy-MM-dd');$quinto=$hoy.AddDays(4).ToString('yyyy-MM-dd');$sexto=$hoy.AddDays(5).ToString('yyyy-MM-dd')
    $reserva=@{eventoId=1;espacioId=3;fechaInicio=$dia;fechaFin=$fin;horaInicio='00:00:00';horaFin='23:59:59'}
    $agendaCreada=Expect 'Agenda de cinco dias' $baseAgenda 'POST' '/api/agenda' $reserva 201
    if(@($agendaCreada.sesiones).Count -ne 5){throw 'No se crearon cinco sesiones'}
    $deadline=[DateTime]::UtcNow.AddSeconds(40)
    do{
       $codigos=(Request $baseQr 'GET' '/api/qr/eventos/1' $null).Data
       if(@($codigos).Count -eq 5){break};Start-Sleep -Milliseconds 500
    }while([DateTime]::UtcNow -lt $deadline)
    if(@($codigos).Count -ne 5){throw 'La generacion automatica no creo cinco QR'}
    $script:checks++;Write-Host '[OK] Generacion automatica de cinco QR diarios'
    $actual=@($codigos | Where-Object {$_.fechaEvento -eq $dia})[0]
    $codigo=Expect 'Regeneracion del QR compartido del dia' $baseQr 'PUT' ("/api/qr/"+$actual.id) @{eventoId=1;fechaEvento=$dia} 200
    $primera=Expect 'Alumno 2 registra asistencia' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=2} 200
    $otra=Expect 'Alumno 3 usa el mismo QR' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=3} 200
    if($primera.asistenciaId -eq $otra.asistenciaId){throw 'Dos alumnos comparten registro de asistencia'}
    $repetida=Expect 'Reintento del alumno 2 sin duplicar' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=2} 200
    if($repetida.registradaAhora -or $repetida.asistenciaId -ne $primera.asistenciaId){throw 'Se duplico asistencia'}
    $futura=@($codigos | Where-Object {$_.fechaEvento -eq $hoy.AddDays(1).ToString('yyyy-MM-dd')})[0]
    $futuro=Expect 'QR del siguiente dia es distinto' $baseQr 'PUT' ("/api/qr/"+$futura.id) @{eventoId=1;fechaEvento=$hoy.AddDays(1).ToString('yyyy-MM-dd')} 200
    if($futuro.token -eq $codigo.token){throw 'Tokens diarios iguales'}
    $null=Expect 'QR de otro dia rechazado' $baseQr 'POST' '/api/qr/validar' @{token=$futuro.token;estudianteId=2} 409
    $null=Expect 'No inscrito rechazado' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=1} 422
    $null=Expect 'Alumno en espera no registra asistencia' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=4} 409
    $imagen=$http.GetByteArrayAsync($baseQr+'/api/qr/'+$actual.id+'/imagen').GetAwaiter().GetResult()
    $form=[Net.Http.MultipartFormDataContent]::new()
    try {
        $bytes=[Net.Http.ByteArrayContent]::new($imagen)
        $bytes.Headers.ContentType=[Net.Http.Headers.MediaTypeHeaderValue]::new('image/png')
        $form.Add($bytes,'imagen','qr.png')
        $form.Add([Net.Http.StringContent]::new('2'),'estudianteId')
        $response=$http.PostAsync($baseQr+'/api/qr/escanear',$form).GetAwaiter().GetResult()
        try {
            $lectura=$response.Content.ReadAsStringAsync().GetAwaiter().GetResult()|ConvertFrom-Json
            if([int]$response.StatusCode -ne 200 -or $lectura.registradaAhora -or $lectura.asistenciaId -ne $primera.asistenciaId){throw 'Escaneo de imagen no conserva asistencia'}
            $script:checks++;Write-Host '[OK] Imagen QR real decodificada y validada mediante Feign'
        } finally { $response.Dispose() }
    } finally { $form.Dispose() }
    $eventoSoporte=(Request $baseSoporte 'GET' '/api/eventos/1' $null).Data
    $nombreEvento=[uri]::EscapeDataString($eventoSoporte.nombre)
    $nombreEspacio=[uri]::EscapeDataString($space.nombre)
    $busqueda=Expect 'Agenda por fecha rango de horas y nombres' $baseAgenda 'GET' ("/api/agenda?fechaInicio="+$dia+"&fechaFin="+$fin+"&horaInicio=10:00:00&horaFin=11:00:00&nombreEvento="+$nombreEvento+"&nombreEspacio="+$nombreEspacio) $null 200
    if(@($busqueda).Count -ne 1){throw 'Busqueda de agenda combinada incorrecta'}
    $ruta="/api/agenda/"+$agendaCreada.id+"/sesiones/"+$cuarto
    $null=Expect 'Mover al quinto dia ocupado se rechaza' $baseAgenda 'PUT' $ruta @{fecha=$quinto;horaInicio='00:00:00';horaFin='23:59:59'} 409
    $null=Expect 'Mover solo cuarto dia al sexto' $baseAgenda 'PUT' $ruta @{fecha=$sexto;horaInicio='00:00:00';horaFin='23:59:59'} 200
    $original=Expect 'Dia original sin sesion efectiva' $baseAgenda 'GET' ("/api/agenda/sesiones?eventoId=1&fecha="+$cuarto) $null 200
    if($null -ne $original -and @($original).Count -gt 0){throw 'El dia original sigue reservado'}
    $null=Expect 'Nuevo dia con sesion efectiva' $baseAgenda 'GET' ("/api/agenda/sesiones?eventoId=1&fecha="+$sexto) $null 200
    $deadline=[DateTime]::UtcNow.AddSeconds(40)
    do{
       $nuevos=(Request $baseQr 'GET' '/api/qr/eventos/1' $null).Data
       if(@($nuevos | Where-Object {$_.fechaEvento -eq $sexto}).Count -eq 1){break};Start-Sleep -Milliseconds 500
    }while([DateTime]::UtcNow -lt $deadline)
    if(@($nuevos | Where-Object {$_.fechaEvento -eq $sexto}).Count -ne 1){throw 'Falta QR del dia reprogramado'}
    $script:checks++;Write-Host '[OK] QR automatico para fecha reprogramada'
    $rutaHoy="/api/agenda/"+$agendaCreada.id+"/sesiones/"+$dia
    $null=Expect 'Suspender solo la sesion de hoy' $baseAgenda 'DELETE' $rutaHoy $null 204
    $null=Expect 'QR de sesion suspendida rechazado' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=2} 409
    $historial=Expect 'Asistencias historicas conservadas' $baseSoporte 'GET' '/api/asistencias?eventoId=1' $null 200
    if(@($historial).Count -ne 2){throw 'Se perdio o duplico el historial'}
    $resumen=Expect 'Resumen usa fechas efectivas' $baseSoporte 'GET' '/api/asistencias/resumen?eventoId=1&estudianteId=2' $null 200
    if($resumen.diasAsistidos -ne 0){throw 'Se conto asistencia de una fecha suspendida'}
    $null=Expect 'Restaurar sesion individual' $baseAgenda 'PUT' $rutaHoy @{fecha=$dia;horaInicio='00:00:00';horaFin='23:59:59'} 200
    $null=Expect 'Cancelar inscripcion' $baseInscripciones 'PUT' ("/api/inscripciones/"+$segunda.id) @{eventoId=1;estudianteId=3;estado='CANCELADO'} 200
    $promovida=Expect 'Baja promueve primero de la cola' $baseInscripciones 'GET' ("/api/inscripciones/"+$espera31.id) $null 200
    $siguiente=Expect 'Segundo de la cola pasa a posicion uno' $baseInscripciones 'GET' ("/api/inscripciones/"+$espera32.id) $null 200
    if($promovida.estado -ne 'INSCRITO' -or $siguiente.estado -ne 'EN_LISTA_ESPERA' -or $siguiente.posicionEspera -ne 1){throw 'Promocion FIFO incorrecta'}
    $null=Expect 'Alumno promovido registra con QR del evento' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=4} 200
    $null=Expect 'Inscripcion cancelada no registra' $baseQr 'POST' '/api/qr/validar' @{token=$codigo.token;estudianteId=3} 409
    $qrProcess.Kill();$qrProcess.WaitForExit()
    $pendiente=Expect 'Agenda se guarda aunque QR este caido' $baseAgenda 'POST' '/api/agenda' @{eventoId=6;espacioId=1;fechaInicio=$dia;fechaFin=$fin;horaInicio='00:00:00';horaFin='23:59:59'} 201
    $solicitudes=Expect 'Solicitud QR queda persistida' $baseAgenda 'GET' '/api/agenda/qr/pendientes' $null 200
    if(@($solicitudes | Where-Object {$_.eventoId -eq 6}).Count -eq 0){throw 'No hay solicitud pendiente para reintentar'}
    if(-not $supportProcess.HasExited){$supportProcess.Kill();$supportProcess.WaitForExit()}
    $null=Expect 'Soporte caido devuelve 503 en Inscripciones' $baseInscripciones 'POST' '/api/inscripciones' @{eventoId=6;estudianteId=1} 503
    [pscustomobject]@{Verificaciones=$script:checks;Resultado='OK';BaseDeDatos='H2 temporal';Logs=$testLogs} | ConvertTo-Json
} finally {
    foreach($p in $processes){if(-not $p.HasExited){$p.Kill();$p.WaitForExit()};$p.Dispose()}
    $http.Dispose()
}

