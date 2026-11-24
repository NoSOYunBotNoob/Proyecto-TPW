# Red de notificaciones

El puerto de este proyecto es `${SERVER_PORT:8094}`. Sus ajustes están al inicio de `src/main/resources/application.properties`; las opciones privadas se conservan en `.env`.

Cada responsable configura:

```properties
INSTANCE_HOST=IP_LAN_DE_ESTE_EQUIPO
EUREKA_HOST=IP_LAN_DEL_EQUIPO_EUREKA
EUREKA_PORT=9099
```

Reemplazar los textos `IP_LAN_...` por las IP reales. Editar el `.env` existente sin borrar las credenciales. `.env.example` explica las opciones. No usar comillas ni `export`. Ejecutar desde la carpeta con `pom.xml` y reiniciar al cambiar los valores.

Con Eureka no hace falta indicar las IP de todas las dependencias. Si se necesita acceso directo a Autenticación, definir `AUTH_BASE_URL=http://IP_AUTH:7072`; configura token y JWKS juntos. Las URL completas antiguas (`EUREKA_URL`, `AUTH_TOKEN_URL`, `JWT_JWK_SET_URI`) tienen prioridad: revisar que no conserven una dirección anterior.

`AUTH_CLIENT_SECRET` identifica a este backend y debe coincidir con `AUTH_NOTIFICACIONES_SECRET` en Autenticación. El token del login identifica al usuario y se sigue enviando como Bearer en Postman. Los clientes internos obtienen su token de servicio automáticamente.

Comprobar `http://IP_DE_ESTE_EQUIPO:PUERTO/actuator/health` desde otro equipo y la dirección anunciada en Eureka. Para un frontend remoto, configurar su origen en `CORS_ALLOWED_ORIGINS`. La conexión propia a MySQL se configura con `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.

La guía completa del equipo está en `EurekaServer/CONFIGURACION-RED-EQUIPO.md`. Los cambios conservan la autenticación y las políticas de acceso entre servicios.
