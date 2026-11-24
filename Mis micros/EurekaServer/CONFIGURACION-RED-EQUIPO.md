# Configuración entre computadoras de EventoITCH

La configuración aplicada está en `C:\Proyecto TPW` (las carpetas anidadas son los proyectos que contienen `pom.xml`). Eureka se modificó en la carpeta de trabajo de esta guía. Las carpetas `integracion-seguridad/<servicio>` son copias de una integración anterior; no son las aplicaciones que se deben ejecutar.

## Qué se encontró

- Autenticación diferencia tokens humanos (`ROLE_*`, con `usuarioId`) de tokens de backend (`SERVICE_*`, `tipo=service`). Un token de usuario válido no autentica las llamadas internas que hace un microservicio.
- La llamada `POST /api/autenticaciones/servicios/token` recibe Basic con el identificador y secreto del backend, además del formulario `grant_type=client_credentials`. Los clientes Feign añaden automáticamente el token obtenido y lo reutilizan hasta su renovación.
- La lista permitida no es una lista de IP. `ServicioTokenController` registra identificadores autorizados y `PoliticaAcceso` decide qué métodos y rutas puede usar cada identidad. Reportes ya figuraba en las políticas de lectura, pero faltaban su secreto en Autenticación y su `.env` local.
- Asistencia tenía una IP fija para token/JWKS, `localhost` en Eureka, credenciales escritas en las propiedades y no importaba `.env`. Se eliminó esa dependencia de una IP antigua, se parametrizaron sus conexiones y se conservaron sus credenciales actuales en `.env`.
- El inventario usado por el sincronizador apuntaba a otras copias de Agenda, Inscripciones y QR. Ahora apunta a los proyectos de `C:\Proyecto TPW` e incluye Reportes.

Reportes agrega consultas de eventos, inscripciones, asistencia, categorías, espacios y participación por estudiante. Entrega JSON y PDF, y reúne los datos consultando siete APIs con su identidad `SERVICE_REPORTES`; no necesita una base propia. Por eso un login exitoso podía coexistir con un fallo al generar el reporte.

## Cambios verificados en el historial

- `702a5c8` cambió `spring.jpa.hibernate.ddl-auto` de `update` a `validate` en Autenticación. Ahora su esquema debe existir y coincidir con las entidades; Hibernate no lo actualiza automáticamente al arrancar.
- Ese mismo commit cambió la duración predeterminada del token humano de 60 a 86400 segundos (24 horas).
- `b8160e0` (`reportes v1`) agregó el microservicio Reportes, sus siete clientes, sus consultas JSON/PDF y sus pruebas. En Autenticación agregó `reportes` a los identificadores admitidos y la propiedad `auth.services.reportes.secret=${AUTH_REPORTES_SECRET:}`.
- La emisión de tokens de servicio y la lista de identidades ya existían antes de `b8160e0`; ese commit las extendió para Reportes. La propiedad nueva no genera una credencial automáticamente. Los `.env` privados no llegan a otra computadora al compartir únicamente el código, por lo que cada despliegue necesita su correspondencia de secretos.

La corrección conserva esas decisiones de emisor, vigencia y esquema, y completa las identidades y direcciones necesarias para la comunicación.

## Lo que configura cada compañero

| Servicio | Puerto predeterminado | Carpeta del proyecto dentro de `C:\Proyecto TPW` |
|---|---:|---|
| Usuarios | 7071 | `eventoitch-usuarios` |
| Autenticación | 7072 | `eventoitch-autenticacion` |
| Reportes | 7074 | `eventoitch-reportes` |
| Categorías | 8081 | `eventoitch-categorias/eventoitch-categorias` |
| Espacios | 8082 | `eventoitch-espacios/eventoitch-espacios` |
| Eventos | 8083 | `eventoitch-eventos/eventoitch-eventos` |
| Asistencia | 8088 | `asistencia/asistencia` |
| Constancias | 8090 | `constancias/constancias` |
| Notificaciones | 8094 | `eventoitch-notificaciones` |
| Clima | 8095 | `eventoitch-clima` |
| Inscripciones | 9091 | `eventoitchInscripciones2` |
| Agenda | 9092 | `eventoitchAgenda2` |
| QR | 9093 | `eventoitchQr2` |

Eureka usa el puerto 9099 y está en la carpeta de trabajo de esta guía. `SERVER_PORT` permite cambiar el puerto propio; el registro anuncia el valor configurado.

En la carpeta de SU proyecto, editar el `.env` existente y conservar sus credenciales y su base. `.env.example` muestra las opciones sin contener secretos. El formato es Java properties: `CLAVE=valor`, sin comillas y sin `export`.

Ejemplo ilustrativo: Eureka está en `192.168.1.10`, este compañero en `192.168.1.31`:

```properties
INSTANCE_HOST=192.168.1.31
EUREKA_HOST=192.168.1.10
EUREKA_PORT=9099
```

`INSTANCE_HOST` es la IP LAN del equipo que ejecuta ese servicio, alcanzable desde las demás computadoras. Cada equipo tiene la suya. `EUREKA_HOST` es el mismo para todos. `localhost` solo sirve cuando todos los procesos están en la misma computadora. Los servicios escuchan en `0.0.0.0` para aceptar conexiones LAN.

Las mismas opciones están al inicio de `src/main/resources/application.properties`: se pueden cambiar los valores predeterminados después de `:`. Si existe la misma opción en `.env`, ese archivo prevalece. Una variable del sistema o un argumento de arranque puede prevalecer sobre ambos. No mantener una IP antigua en `EUREKA_URL`, `AUTH_TOKEN_URL` o `JWT_JWK_SET_URI`: las URL completas tienen prioridad sobre las opciones simples.

Arrancar desde el directorio que contiene `pom.xml`, porque `.env` se busca respecto al directorio del proceso. En Spring Tools revisar el directorio de trabajo de la configuración de ejecución. Reiniciar los procesos tras cambiar configuración o credenciales.

## Autenticación y destinos

Con Eureka no se necesita escribir la IP de cada dependencia. Los nombres `eventoitch-autenticacion`, `eventoitchAgenda2`, `eventoitchInscripciones2` y los demás se resuelven mediante el registro. Las direcciones anunciadas en Eureka deben ser las IP reales de sus equipos.

Si se necesita conectar directamente con Autenticación, una sola opción configura tanto token como JWKS:

```properties
AUTH_BASE_URL=http://192.168.1.20:7072
```

Si no se define, se usa Eureka. No combinar una URL directa antigua de JWKS con un servidor nuevo de Autenticación: las claves deben corresponder al emisor del token.

Una dependencia concreta también admite una URL directa, por ejemplo `AGENDA_URL=http://192.168.1.31:9092`. Se coloca la base `http://IP:PUERTO`, sin añadir `/api`. Dejarla sin definir usa Eureka. El archivo de ejemplo de cada servicio enumera sus destinos.

Para MySQL se conserva la conexión existente. `DB_URL` permite indicar la URL completa de la base propia, `DB_USERNAME` y `DB_PASSWORD` sus credenciales. La IP de MySQL puede ser distinta a la del microservicio. El perfil `cloud` sigue exigiendo esos tres valores de base de datos.

## Credenciales de la lista permitida

Por ejemplo, Reportes usa `auth.client-id=reportes` y `AUTH_CLIENT_SECRET` en SU `.env`. Autenticación guarda exactamente la misma credencial bajo `AUTH_REPORTES_SECRET`. Cada backend tiene su propio secreto, de al menos 32 caracteres. No reemplazar esas credenciales por el token del usuario.

Los doce pares locales quedaron sincronizados, conservando los existentes y creando el que faltaba para Reportes. Para volver a sincronizar en esta computadora:

```powershell
.\integracion-seguridad\configurar-identidades-locales.ps1
```

El script muestra identificadores, no secretos. Primero valida las rutas y credenciales; después actualiza los `.env` correspondientes. Su inventario es `integracion-seguridad/servicios-equipo.json`. Si cada proyecto está en una computadora distinta, trasladar a cada compañero únicamente la credencial de su propio servicio por el canal acordado y mantener la correspondencia en Autenticación. No copiar el `.env` completo de Autenticación a todos los equipos.

Postman sigue enviando `Authorization: Bearer <token-del-login>` a las APIs públicas. Las llamadas de backend llevan su identidad automáticamente. ADMIN, DOCENTE y ORGANIZADOR pueden consultar reportes; ESTUDIANTE puede consultar únicamente su propia participación. Un token válido puede recibir 403 si su rol no permite esa ruta.

## Verificación en la red del equipo

1. Iniciar Eureka (9099), Usuarios (7071) y Autenticación (7072); después las dependencias y Reportes (7074).
2. Desde otra computadora, abrir `http://IP:PUERTO/actuator/health` de cada servicio. Debe responder `UP`.
3. Revisar el panel de Eureka. Cada instancia debe anunciar la IP LAN de su responsable, nunca `localhost` cuando se trabaja entre equipos. Evitar ejecutar a la vez copias viejas del mismo servicio registradas en el mismo Eureka.
4. Iniciar sesión en Autenticación y consultar `GET /api/reportes/eventos` con el token de un usuario autorizado.
5. Si hay timeout o conexión rechazada, comprobar red, puerto, proceso y reglas de acceso de Windows para ese puerto. Si hay 401, comprobar vigencia, firma y servidor de autenticación. Si hay 403, comprobar el rol humano o la política del servicio. Si el mensaje menciona `AUTH_CLIENT_SECRET`, comprobar el par de credenciales del backend que falló.

Si se usa un navegador desde otra computadora, definir `CORS_ALLOWED_ORIGINS` con el origen del frontend (incluyendo esquema y puerto), por ejemplo `http://192.168.1.40:5173`. Postman no depende de CORS.

## Pruebas reproducibles

`integracion-seguridad/validar-red.ps1` ejecuta las suites Maven de los 14 proyectos y guarda logs en `target/validacion-red`. Usa el JDK indicado en `JAVA_HOME` (estos proyectos mezclan Java 21 y 25; un JDK compatible con 25 puede compilar ambos). Las dependencias se obtienen del caché de Maven. El script carga Mockito como agente para evitar el autoacoplamiento bloqueado en entornos restringidos.

`integracion-seguridad/probar-red-real.py` inicia diez procesos reales con H2, claves de firma de prueba y puertos locales temporales. Verifica login, los doce pares de credenciales locales, tokens de backend, acceso permitido y denegado, y reportes JSON/PDF a través de Eureka. Usa los classpaths producidos por las suites. No se conecta a las bases MySQL ni envía correos. Detiene sus propios procesos al finalizar y guarda evidencia sin tokens ni secretos en `target/prueba-red-real-*`.

La conectividad entre las computadoras de los compañeros requiere ejecutar también los pasos de verificación LAN anteriores. Una prueba local no certifica sus IP, cortafuegos o disponibilidad.

## Resultado verificado el 23 de noviembre de 2026

- 404 pruebas de los 14 proyectos: cero fallos, cero errores y cero pruebas omitidas.
- 51 comprobaciones de integración aprobadas con diez procesos reales y bases H2 aisladas: login, doce pares de credenciales, tokens de servicio, creación de un evento con validaciones entre APIs, consultas de Reportes a sus siete dependencias, cinco reportes JSON y sus cinco PDF, y participación propia del estudiante.
- Se comprobó el rechazo de secretos incorrectos, de tokens humanos en rutas internas, de un servicio sin permiso y de estudiantes intentando consultar reportes administrativos o la participación de otra persona.
- Los procesos temporales se cerraron al terminar. La prueba no utilizó las bases MySQL del equipo.

Evidencia resumida: `output/validacion-red-suites.json`, `output/validacion-red-integracion.json` y `output/auditoria-configuracion.json`. Logs de integración: `target/prueba-red-real-20261123-165344/`.

## Comprobación de descarga desde GitHub

Se consultó el repositorio remoto y `main` seguía en `b8b5fc7b9fbd9fac83a72dcfc3af4afc79215c8e`. Las correcciones locales de red, ejemplos y guías aún no estaban en ese commit. Descargar esa versión no entrega los cambios preparados en esta computadora.

Se extrajeron los archivos versionados en una carpeta limpia, sin `.env`, claves privadas ni `target` anteriores. Los 14 proyectos compilaron con JDK 26 y las dependencias de Maven disponibles en caché. En una computadora nueva Maven necesita acceso a sus repositorios para la primera descarga. Varios proyectos requieren Java 25; Java 21 no basta para todos.

El verificador detectó configuración privada incompleta en los trece microservicios de esa copia; Eureka puede funcionar sin ella en modo local. Al suministrar por separado la configuración correspondiente a cada proyecto, los catorce pasaron la comprobación local. También se verificó que el script rechaza JDK 21 en un proyecto que requiere Java 25. Esto comprueba presencia y formato de configuración, no conectividad MySQL, tablas o permisos reales de otra computadora.

Cada proyecto tiene preparados estos archivos para versionar:

- `PRIMER-ARRANQUE.md`: requisitos, configuración y orden de ejecución.
- `.env.example`: IP y campos privados que cada responsable debe completar.
- `verificar-equipo.ps1`: verifica JDK y configuración; con `-ComprobarHttp` comprueba salud, Eureka e identidad del backend.
- `POSTMAN-EQUIPO.postman_collection.json`: salud, JWKS, login y consulta autenticada; Reportes incluye también PDF. El login guarda el token y el identificador del usuario automáticamente. No contiene credenciales reales.

Las catorce colecciones se comprobaron como JSON y se verificaron sus scripts de login, limpieza del token anterior, caracteres especiales y encabezado PDF. Esa comprobación de scripts no equivale a ejecutar la interfaz de Postman en las computadoras de los compañeros. Las rutas HTTP y sus permisos se verificaron en la integración descrita arriba; cada responsable debe completar las URL y usar una cuenta con el rol requerido.

Las contraseñas de MySQL se conservan en los `.env` privados de esta computadora; las propiedades ya no incluyen esos valores como predeterminados. Para un despliegue nuevo, el responsable debe recibir sus datos de conexión y su secreto de backend por separado. La base debe estar preparada y las dependencias deben estar ejecutándose en direcciones alcanzables.

Se preparó `output/cambios-para-repositorio.zip` con los archivos nuevos y modificados, respetando la estructura de carpetas de la raíz del repositorio. Excluye `.env`, claves privadas y archivos compilados; se comprobó que no contenga los valores privados actuales. El paquete no se ha publicado en GitHub. Antes de que los compañeros descarguen esas mejoras, hace falta revisar, versionar y publicar sus archivos.
