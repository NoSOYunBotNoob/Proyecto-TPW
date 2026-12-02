# Red local de los microservicios

Los 14 proyectos se ejecutan en esta maquina. Las conexiones HTTP internas y Eureka usan `localhost`; cambiar de red no requiere editar una IP. Cada proyecto contiene `GUIA_RED.md` con sus destinos y las variables para distribuirlo entre equipos.

## Puertos y guias

| Proyecto | Direccion local | Guia |
| --- | --- | --- |
| eventoitch-usuarios | http://localhost:7071 | [Configuracion](eventoitch-usuarios/GUIA_RED.md) |
| eventoitch-autenticacion | http://localhost:7072 | [Configuracion](eventoitch-autenticacion/GUIA_RED.md) |
| eventoitch-reportes | http://localhost:7074 | [Configuracion](eventoitch-reportes/GUIA_RED.md) |
| eventoitch-categorias | http://localhost:8081 | [Configuracion](eventoitch-categorias/GUIA_RED.md) |
| eventoitch-espacios | http://localhost:8082 | [Configuracion](eventoitch-espacios/GUIA_RED.md) |
| eventoitch-eventos | http://localhost:8083 | [Configuracion](eventoitch-eventos/GUIA_RED.md) |
| asistencia | http://localhost:8088 | [Configuracion](asistencia/GUIA_RED.md) |
| constancias | http://localhost:8090 | [Configuracion](constancias/GUIA_RED.md) |
| eventoitch-notificaciones | http://localhost:8094 | [Configuracion](eventoitch-notificaciones/GUIA_RED.md) |
| eventoitch-clima | http://localhost:8095 | [Configuracion](eventoitch-clima/GUIA_RED.md) |
| eventoitchInscripciones2 | http://localhost:9091 | [Configuracion](eventoitchInscripciones2/GUIA_RED.md) |
| eventoitchAgenda2 | http://localhost:9092 | [Configuracion](eventoitchAgenda2/GUIA_RED.md) |
| eventoitchQr2 | http://localhost:9093 | [Configuracion](eventoitchQr2/GUIA_RED.md) |
| EurekaServer | http://localhost:9099 | [Configuracion](EurekaServer/GUIA_RED.md) |

## Aplicar la configuracion

Reinicia los 14 proyectos en Spring Tools: primero Eureka, despues Usuarios y Autenticacion, y luego el resto. Configura el directorio de trabajo de cada lanzamiento en su propia carpeta. Revisa Environment y Arguments en Run Configurations si una IP antigua persiste: esas opciones pueden sustituir los valores locales.

Abre http://localhost:9099 y confirma que hay 13 clientes registrados en estado UP. El servidor Eureka no se registra como cliente. Las llamadas directas a localhost no necesitan que el registro este listo, aunque la disponibilidad de cada destino sigue siendo necesaria.

Las URLs HTTP internas usan localhost. La base de datos, el correo y los proveedores externos conservan su configuracion independiente. Los secretos siguen en archivos locales ignorados por Git.
