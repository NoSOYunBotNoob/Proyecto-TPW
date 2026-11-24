# Primer arranque de inscripciones desde el repositorio

La unicidad por agenda se migra automáticamente en MySQL al iniciar,
antes de la validación de Hibernate. La cuenta de la base necesita permiso
ALTER la primera vez. Descargar también las versiones actualizadas de QR y
Asistencia. Ver `INSCRIPCIONES-POR-AGENDA.md`; no ejecutar el SQL manual
después de la migración automática.

1. Entrar en esta carpeta, donde estan `pom.xml` y `mvnw.cmd`. Usar el codigo fuente para modificar el servicio.
2. Instalar el JDK indicado por `java.version` en `pom.xml` y configurar `JAVA_HOME`. Maven puede descargar sus dependencias en la primera ejecucion.
3. Copiar `.env.example` a `.env` solo si todavia no existe. Completar los campos vacios. Cada responsable recibe la credencial privada de su backend y los datos de su base por separado del repositorio. El responsable de Autenticacion debe conservar la credencial correspondiente como `AUTH_<SERVICIO>_SECRET`.
4. Configurar `INSTANCE_HOST` con la IP LAN de este equipo y `EUREKA_HOST` con la del registro compartido. Mantener accesibles los puertos entre equipos. Las bases y sus tablas deben estar preparadas: los servicios con `ddl-auto=validate` comprueban el esquema y no lo crean.
5. Ejecutar `.\verificar-equipo.ps1`. Rechaza variables faltantes y un JDK incompatible sin mostrar secretos.
6. Ejecutar `.\mvnw.cmd spring-boot:run`. Iniciar primero Eureka, Usuarios y Autenticacion; para consultas que integran datos, tambien deben estar en ejecucion sus dependencias. Este servicio usa el puerto 9091, salvo que se cambie `SERVER_PORT`.
7. Ejecutar `.\verificar-equipo.ps1 -ComprobarHttp` con los servicios iniciados. Comprueba salud, Eureka y, en los backends, su identidad con Autenticacion.
8. Importar `POSTMAN-EQUIPO.postman_collection.json`. Seleccionar `No environment` para estos ejemplos. En las Variables de la coleccion cambiar `servicio_url`, `autenticacion_url`, `username` y `password`. Ejecutar las peticiones en orden. El login guarda automaticamente `token` y `usuario_id` en la coleccion.

La consulta general de la coleccion usa una cuenta ADMIN, DOCENTE u ORGANIZADOR segun el servicio; `me` admite el usuario autenticado y las notificaciones se consultan para el usuario del login. Los roles y los datos disponibles determinan que otras operaciones puede realizar cada usuario. No se colocan secretos de backend en Postman.

Si aparece 401, revisar el login, el token y el emisor. Si aparece 403, revisar el rol o la ruta solicitada. Si aparece 503 y se menciona identidad del servicio, revisar `AUTH_CLIENT_SECRET` y su correspondencia en Autenticacion. Un error de conexion requiere revisar IP, puerto, proceso y acceso de red. Para los PDF usar `Accept: application/pdf`.

Estos archivos deben estar incluidos en el commit que se publique; un archivo que solo existe en la computadora del desarrollador no aparece al clonar o descargar GitHub. Las pruebas locales del equipo no certifican las IP, bases o reglas de red de otra computadora.
