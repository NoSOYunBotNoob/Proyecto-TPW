# Gateway en Railway

## Configuración preparada

Docker multietapa con Java 21, conservando las versiones del POM. Railway realiza la compilación remota; no se ejecutó Maven, Java, Docker ni pruebas de aplicación desde Codex.

Autenticación se revisó en Railway el 9/12/2026: servicio `autenticacionv2` Online, repositorio `tioanto2018-art/autenticacionv2`, rama `main` con autodespliegue, Dockerfile detectado, dominio público HTTPS y puerto interno 7072. Su Dockerfile local usa Java 25; Gateway conserva Java 21. Esta observación no valida el login ni las llamadas entre servicios.

## Crear el servicio

1. En el mismo proyecto de Railway, agregar un servicio desde GitHub: `tioanto2018-art/gateway`, rama `main`.
2. Dejar Root Directory en la raíz del repositorio. Railway detecta `Dockerfile`. No definir Build Command ni Start Command adicionales.
3. En Variables → Raw Editor, cargar el contenido del archivo local `.env.railway`. No cargar el `.env` de desarrollo ni copiar variables de BD/JWT de Autenticación.
4. En Settings → Networking, generar un dominio público con Target Port **8080**. El archivo usa referencias `${{RAILWAY_PUBLIC_DOMAIN}}` que Railway resuelve al tener dominio.
5. En Settings → Deploy, configurar Healthcheck Path `/actuator/health/readiness`, timeout 300 s y reinicio On Failure. La sonda confirma disponibilidad del Gateway, no la de los proveedores.
6. Aplicar los cambios y revisar el despliegue. Si se modifica `PORT`, ajustar también Target Port; el Dockerfile da prioridad a `PORT`.

## Variables y navegador

`.env.railway` contiene credenciales reales de Eureka y está excluido de Git y Docker. Sus referencias son para el Raw Editor de Railway; no usarlo como `.env` local. Los metadatos Eureka anuncian HTTPS/443 del dominio público, nunca el puerto 8080 a otras máquinas.

`CORS_ALLOWED_ORIGINS` debe contener los orígenes exactos del frontend, separados por comas y sin barra final, rutas ni comodines. Mientras no se indique un frontend desplegado, se conservan los orígenes locales existentes. `GATEWAY_COOKIE_SECURE=true` es obligatorio para la escucha pública. `GATEWAY_COOKIE_SAME_SITE=None` permite el frontend en otro sitio HTTPS; el navegador puede restringir cookies de terceros. Para producción conviene dominio compartido o proxy del frontend hacia `/backend`.

Se mantienen CSRF, cookie HttpOnly, rutas explícitas y permisos existentes. Los proveedores deben estar registrados en Eureka con hostname, protocolo y puerto accesibles desde Railway; resolver el nombre no garantiza conectividad. Para Autenticación, comprobar que Eureka anuncia `https://autenticacionv2-production.up.railway.app:443`, no `localhost:7072` ni una dirección privada inaccesible desde otras nubes.

No se han ejecutado peticiones funcionales ni se declara Gateway desplegado por preparar este repositorio. El usuario carga las variables y realiza el despliegue; H1–H11/P01–P12 conservan sus estados.

Referencias: [Dockerfiles](https://docs.railway.com/builds/dockerfiles), [healthchecks](https://docs.railway.com/deployments/healthchecks).
