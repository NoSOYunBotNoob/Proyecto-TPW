# Usuarios, Autenticación y Eureka

## Qué cambió

Todos los servicios de negocio validan JWT RS256 mediante la clave pública JWKS de Autenticación. Se comprueban firma, vigencia, emisor, audiencia e identidad. Los roles del claim roles conservan ROLE_ y SERVICE_. No se comparte la clave privada. Los servicios se localizan por el nombre registrado en Eureka; las URL explícitas son una alternativa configurable para pruebas.

Eureka descubre instancias y muestra su salud; no retransmite peticiones ni sustituye un gateway, las métricas o los registros centralizados. Las conexiones HTTP van directamente de la VM que llama a la VM destino.

Las consultas SQL ajenas a Usuarios se sustituyeron por /api/usuarios/internal/{id} en Inscripciones, QR, Constancias, Notificaciones y Eventos. Agenda no consultaba Usuarios. Eventos verifica además el rol activo del organizador en Autenticación, no su categoría de perfil. Una categoría Organizador por sí sola no otorga autoridad.

## Permisos iniciales

| Identidad | Permisos |
|---|---|
| ADMIN | Administración de usuarios, credenciales, roles y operaciones de negocio. Los endpoints internos siguen reservados a servicios. |
| ORGANIZADOR / DOCENTE | Gestión operativa de eventos, agendas, QR, asistencias y constancias; lectura de estudiantes y docentes. |
| ESTUDIANTE | Catálogos y agendas; inscripción y cancelación propia; escaneo QR propio; asistencias y constancias propias. |
| USUARIO / INVITADO | Consulta de catálogos, agendas, perfil propio y notificaciones propias. |
| SERVICE_* | Solo rutas entre servicios expresamente permitidas; no hereda privilegios de ADMIN. |

Las modificaciones de Espacios y Categorías requieren ADMIN. Cada destinatario consulta sus propias notificaciones, incluso si es docente u organizador. El administrador puede administrarlas. El filtro del navegador no reemplaza estas reglas del backend.

El registro directo de credenciales para un usuarioId existente requiere ADMIN para impedir apropiaciones de cuenta. El personal crea el perfil en Usuarios y luego su cuenta en Autenticación. No se implementó un autorregistro público por correo ni recuperación de contraseña; requieren un flujo de verificación de titularidad.

## Ejecución local

1. Ejecutar las migraciones anteriores del proyecto si siguen pendientes. Esta integración de seguridad no altera esquemas ni datos de las bases reales.
2. Iniciar Eureka (9099), Usuarios (7071), Autenticación (7072) y los demás servicios.
3. Al crear una base nueva, activar AUTH_ADMIN_INITIALIZE=true solo para configurar el administrador inicial y establecer AUTH_ADMIN_USERNAME / AUTH_ADMIN_PASSWORD. Usar una contraseña de al menos 12 caracteres. El inicializador trabaja en segundo plano después de que Autenticación esté lista y reintenta el descubrimiento; así evita la dependencia circular entre Usuarios y JWKS. Después dejarlo desactivado.
4. Iniciar los procesos desde su carpeta de proyecto para que Spring lea el archivo local .env. No compartir estos archivos ni keys/private.pem en Git.

Se preparan credenciales locales distintas por servicio mediante configurar-identidades-locales.ps1. El script conserva las credenciales ya configuradas en Autenticación y sincroniza los clientes sin mostrar valores. Cada servicio usa auth.client-secret; Autenticación conserva auth.services.<servicio>.secret. AUTH_CLIENT_SECRET y AUTH_<SERVICIO>_SECRET permiten configurarlos mediante variables de entorno.

React nunca recibe secretos de servicio ni la clave privada. Los clientes backend obtienen tokens de servicio con POST /api/autenticaciones/servicios/token (Basic, formulario grant_type=client_credentials). Los tokens duran 120 segundos y se reutilizan en memoria hasta su renovación. Si falta una identidad o Autenticación no está disponible, la operación se rechaza; no se continúa anónimamente. Las claves públicas y los tokens en caché permiten validar sin consultar la base de Autenticación en cada petición.

## React

POST /api/autenticaciones/login recibe username y password y devuelve token, tipo, expiraEn, usuarioId y roles. Enviar Authorization: Bearer <token> en las peticiones a cada API. GET /api/usuarios/me devuelve el perfil propio. Usar roles para mostrar navegación y componentes; responder a 401 solicitando login y a 403 indicando falta de permiso.

CORS_ALLOWED_ORIGINS acepta orígenes separados por coma; los valores locales son http://localhost:5173 y http://localhost:3000. La aplicación usa Bearer sin cookies de sesión. La página de prueba escanear.html ahora pide también el token de acceso y lo mantiene únicamente en memoria; el ID enviado se contrasta con el JWT. En React se puede enviar usuarioId de la sesión en lugar de pedirlo.

Los roles modificados y las bajas de usuarios impiden nuevos inicios de sesión, pero un JWT ya emitido conserva su validez conforme a su expiración y a la tolerancia de reloj del validador. La expiración declarada es de 60 segundos por defecto, configurable con JWT_EXPIRATION. No existe aún revocación inmediata o refresh token; cerrar sesión en React debe descartar el token.

## Una VM por servicio

Activar SPRING_PROFILES_ACTIVE=cloud y definir en cada VM:

- INSTANCE_HOST: IP privada o DNS alcanzable desde las demás VM; nunca localhost.
- EUREKA_URL: dirección de Eureka terminada en /eureka/. Si el registro usa Basic, incluir las credenciales del registro en esa configuración privada.
- SERVER_PORT, DB_URL, DB_USERNAME y DB_PASSWORD: conexión exclusivamente a la base propia.
- AUTH_CLIENT_SECRET: secreto de esa VM. Configurar su correspondencia AUTH_<SERVICIO>_SECRET en la VM de Autenticación.
- JWT_ISSUER y JWT_AUDIENCE: iguales en la flota si se modifican los valores predeterminados.
- CORS_ALLOWED_ORIGINS: origen HTTPS real de React.

En Eureka cloud configurar EUREKA_USER y EUREKA_PASSWORD (mínimo 16 caracteres). El proceso no arranca sin estas credenciales en ese perfil. Mantener el registro y los endpoints internos en la red privada, con reglas de acceso entre VM y TLS donde se expongan APIs. El perfil local permite el panel sin Basic si no se configuraron credenciales.

Persistir keys/private.pem y keys/public.pem en Autenticación (rutas JWT_PRIVATE_KEY_PATH / JWT_PUBLIC_KEY_PATH) para conservar la firma tras un reinicio. Si falta solo una clave, el servicio falla en lugar de reemplazar silenciosamente la pareja. La rotación coordinada de claves requiere un procedimiento separado.

GET /actuator/health y sus sondas no exponen detalles de la base; Eureka utiliza esa salud para el estado de la instancia. Otros endpoints Actuator no quedan abiertos por defecto. En Notificaciones, SMTP no determina la salud del canal de aplicación: management.health.mail.enabled queda desactivado por defecto para que un correo pendiente no retire de Eureka un servicio que sí entrega avisos. SMTP_HEALTH_ENABLED permite activarlo expresamente.

No es necesario fijar EVENTOS_URL, AGENDA_URL, INSCRIPCIONES_URL, USUARIOS_URL ni las restantes URL de clientes al usar Eureka. Las URL explícitas omiten el descubrimiento para ese cliente. JWKS y la emisión de tokens también usan descubrimiento por defecto.

## Pruebas

Las suites incluyen JWT vencido, firma ajena, token alterado, emisor y audiencia incorrectos, CORS, separación de permisos, propiedad del recurso y lógica anterior de sesiones. Se usan H2, servidores HTTP locales y dobles de prueba; no se envían correos reales ni se modifican bases reales.

integracion-seguridad/probar-eureka-auth.ps1 levanta Eureka, Usuarios, Autenticación, Agenda, Inscripciones, Clima y Notificaciones reales, registra dos catálogos simulados y prueba el flujo autenticado sin fijar URL de clientes. Los registros y resultados quedan en evidencia-*/. Las claves allí generadas son exclusivamente de prueba.




## Resultado final verificado

| Servicio | Pruebas |
|---|---:|
| agenda | 81 |
| inscripciones | 45 |
| qr | 39 |
| eventos | 22 |
| espacios | 14 |
| categorias | 14 |
| asistencia | 22 |
| constancias | 19 |
| clima | 21 |
| notificaciones | 22 |
| usuarios | 14 |
| autenticacion | 8 |
| Eureka | 5 |

Total: 326 pruebas sin fallos ni errores, más 18 comprobaciones integradas por HTTP y Eureka.

La integración utilizó siete procesos de servicio reales, incluido Eureka. Eventos, Espacios y el proveedor meteorológico se simularon; no se certifica aquí la conectividad de futuras VM ni credenciales SMTP reales. No se modificaron las bases actuales ni se enviaron correos.

Evidencia local: integracion-seguridad/resultados-suites.json y integracion-seguridad/evidencia-e12dec3d255844d4be57b257d0396e64/resultados.json.

Se verificó además que Spring resuelve las identidades desde los archivos locales de los doce servicios y que existen once secretos diferentes con correspondencia en Autenticación.

La configuración se contrastó con las guías oficiales de [JWT en Spring Security](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html) y [descubrimiento y salud en Spring Cloud Netflix](https://docs.spring.io/spring-cloud-netflix/reference/spring-cloud-netflix.html).

Se agregaron doce pruebas de propiedades de conexión (una por proyecto) para impedir cierres de variables separados por saltos de línea. La validación offline con Spring comprueba también que la URL de cada base y sus variables se resuelven sin iniciar conexiones.


