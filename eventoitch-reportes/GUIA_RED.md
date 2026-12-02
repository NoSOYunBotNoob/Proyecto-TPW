# Red de eventoitch-reportes

Este proyecto escucha en http://localhost:7074. Las conexiones internas usan localhost para ejecutar los 14 proyectos en una sola maquina.

## Ejecutar en esta maquina

En Spring Tools, abre Run Configurations y configura el directorio de trabajo como la carpeta de este proyecto, donde estan `pom.xml` y `.env`. Reinicia la aplicacion despues de cambiar `.env`, `application.properties` o variables de la configuracion de lanzamiento. Una variable de entorno o un argumento de lanzamiento puede sustituir los valores del archivo.

La configuracion local es:

```properties
# Red local para ejecutar todos los proyectos en esta maquina.
INSTANCE_HOST=localhost
SERVER_ADDRESS=localhost
SERVER_PORT=7074
EUREKA_HOST=localhost
EUREKA_PORT=9099
EUREKA_URL=http://localhost:9099/eureka/
EUREKA_ENABLED=true
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000
AGENDA_URL=http://localhost:9092
ASISTENCIA_URL=http://localhost:8088
CATEGORIAS_URL=http://localhost:8081
ESPACIOS_URL=http://localhost:8082
EVENTOS_URL=http://localhost:8083
INSCRIPCIONES_URL=http://localhost:9091
USUARIOS_URL=http://localhost:7071
```

Inicia Eureka primero y despues los demas servicios. La disponibilidad HTTP se comprueba con:

```powershell
Invoke-RestMethod http://localhost:7074/actuator/health
```

La respuesta debe indicar `UP`. Los endpoints de negocio requieren JWT de usuario o las credenciales del servicio autorizado. La salud `UP` no demuestra que una llamada a otro servicio funcione.

## Destinos HTTP internos

| Variable | Destino | Direccion local |
| --- | --- | --- |
| `AGENDA_URL` | eventoitchAgenda2 | http://localhost:9092 |
| `ASISTENCIA_URL` | asistencia | http://localhost:8088 |
| `CATEGORIAS_URL` | eventoitch-categorias | http://localhost:8081 |
| `ESPACIOS_URL` | eventoitch-espacios | http://localhost:8082 |
| `EVENTOS_URL` | eventoitch-eventos | http://localhost:8083 |
| `INSCRIPCIONES_URL` | eventoitchInscripciones2 | http://localhost:9091 |
| `USUARIOS_URL` | eventoitch-usuarios | http://localhost:7071 |

## Distribuir entre equipos

Usa la IPv4 LAN del equipo que ejecuta cada destino. `localhost` siempre identifica la maquina del proceso que hace la llamada; no sirve para alcanzar otro equipo.

| Variable | Valor al distribuir |
| --- | --- |
| `INSTANCE_HOST` | IP del equipo que ejecuta este proyecto |
| `SERVER_ADDRESS` | `0.0.0.0` para aceptar conexiones desde la LAN |
| `EUREKA_HOST` | IP del equipo que ejecuta Eureka |
| `EUREKA_URL` | `http://IP_EUREKA:9099/eureka/` |
| `AGENDA_URL` | `http://IP_AGENDA:9092`, usando la IP del equipo de eventoitchAgenda2 |
| `ASISTENCIA_URL` | `http://IP_ASISTENCIA:8088`, usando la IP del equipo de asistencia |
| `CATEGORIAS_URL` | `http://IP_CATEGORIAS:8081`, usando la IP del equipo de eventoitch-categorias |
| `ESPACIOS_URL` | `http://IP_ESPACIOS:8082`, usando la IP del equipo de eventoitch-espacios |
| `EVENTOS_URL` | `http://IP_EVENTOS:8083`, usando la IP del equipo de eventoitch-eventos |
| `INSCRIPCIONES_URL` | `http://IP_INSCRIPCIONES:9091`, usando la IP del equipo de eventoitchInscripciones2 |
| `USUARIOS_URL` | `http://IP_USUARIOS:7071`, usando la IP del equipo de eventoitch-usuarios |

No hay una IP LAN fija que sirva para todas las redes. Si cambia la direccion de un equipo, actualiza los emisores que apuntan a ese destino y reinicialos. Con las URLs de destino vacias, Feign puede usar Eureka; en ese caso cada servicio debe anunciar su IP correcta mediante `INSTANCE_HOST`. Una URL explicita tiene prioridad sobre el descubrimiento.

## Claves y servicios externos

Los secretos `SERVICE_*_SECRET` se conservan en `.env` o en variables de entorno. El secreto del emisor debe coincidir en sus receptores autorizados. No copies los valores a esta guia ni a Git.
La copia de public.pem se incluye en el servicio. JWT_PUBLIC_KEY_LOCATION permite sustituirla por un archivo local; no necesita una IP ni descargarla desde autenticacion.
DB_URL, DB_USERNAME y DB_PASSWORD corresponden a la base propia del servicio. La configuracion local de HTTP no cambia el servidor de base de datos existente.
