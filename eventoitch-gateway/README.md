# EventoITCH Gateway

Despliegue Railway: ver [RAILWAY.md](RAILWAY.md). Dockerfile preparado con Java 21; variables reales solo en `.env.railway` local, excluido de Git y Docker.

Proyecto Spring Boot independiente adicional a los 13 servicios de negocio. Entrada local configurable: http://localhost:8080. No necesita base de datos, credenciales propias ni secretos JWT.

## Estado vigente: primera parte del frontend

Implementados en fuente el transporte web con cookie HttpOnly, CSRF, CORS y los adaptadores de sesión. Revisión exclusivamente estática; no se resolvieron dependencias, compiló, inició ni validó mediante HTTP. Autenticación y los otros 12 servicios conservan sus contratos y validaciones.

Chrome → /backend/... → Gateway → servicio resuelto con Eureka/LoadBalancer.

Las rutas de negocio están en RutasGatewayConfig, agrupadas por alias/método y con endpoints explícitos. Se elimina /backend/{alias} y se mantiene el camino /api/... del proveedor. Hay 162 contratos sin HEAD, 258 con HEAD y 61 grupos en 13 servicios. No se exponen rutas exclusivamente internas, bootstrap, coordinación privada, Eureka ni Actuator de proveedores.

| Alias | Nombre Eureka |
| --- | --- |
| autenticacion | eventoitch-autenticacion |
| usuarios | eventoitch-usuarios |
| categorias | eventoitch-categorias |
| espacios | eventoitch-espacios |
| eventos | eventoitch-eventos |
| agenda | eventoitchAgenda2 |
| inscripciones | eventoitchInscripciones2 |
| qr | eventoitchQr2 |
| asistencia | asistencia |
| constancias | constancias |
| notificaciones | eventoitch-notificaciones |
| clima | eventoitch-clima |
| reportes | eventoitch-reportes |

## Contrato de sesión para el navegador

| Método | Endpoint | Comportamiento |
| --- | --- | --- |
| GET | /backend/sesion/csrf | Devuelve headerName y csrfToken enmascarado por Spring Security y establece cookie CSRF HttpOnly |
| POST | /backend/sesion/login | Recibe username/password, llama al login actual, guarda el JWT en cookie y devuelve solo identidad/vencimiento |
| GET | /backend/sesion/me | Consulta /api/autenticaciones/me con el JWT de la cookie y devuelve identidad sin JWT |
| POST | /backend/sesion/logout | Solicita revocación al logout actual, borra cookies de autenticación/CSRF y devuelve revocada |

Todas las mutaciones requieren el encabezado X-XSRF-TOKEN con el valor obtenido en /csrf, incluidos login y logout. Se conserva el handler XOR de Spring Security; React no lee la cookie CSRF. Un rechazo CSRF devuelve 403 con codigo CSRF_INVALIDO. Después de login/logout se borra la cookie CSRF y la siguiente operación obtiene un token nuevo. No se repiten mutaciones automáticamente.

Los dos caminos antiguos /backend/autenticacion/api/autenticaciones/login y /logout ya no se reenvían; así no queda un login paralelo que exponga el JWT. El endpoint original dentro de Autenticación no se modifica. La entrada web rechaza Authorization enviado por el navegador; el filtro agrega Bearer únicamente desde la cookie y retira Cookie antes del reenvío. Los proveedores siguen comprobando firma, sesión, roles y propiedad. El Gateway no concede permisos por decodificar claims ni emite/renueva JWT.

El login devuelve únicamente campos permitidos, como usuarioId, username, roles, aprobada y expiraEn. El GET de identidad no necesita un contrato interno: reutiliza /me. Solo después de respuesta satisfactoria del emisor o de /me se lee exp para presentar vencimiento; leerlo no valida la firma. La cookie vence como máximo con el JWT. No hay refresh tokens ni persistencia de sesiones nueva; Autenticación conserva su base y su mecanismo de revocación.

Logout con revocada=false significa que se borró el acceso local pero no se confirmó la revocación remota. Si la petición ni siquiera alcanza Gateway, el cliente conserva el estado y permite reintentar; no promete que la cookie se haya borrado. Un 401 de proveedor elimina la cookie en la respuesta. No registrar JWT, cuerpos de credenciales ni cabeceras de autenticación.

## Configuración e inicio manual

Versiones conservadas: Spring Boot 4.1.1, Spring Cloud 2025.1.3 y Java 21. Se incluyen POM, Maven Wrapper, .env local sin secretos y .env.example. Importar esta carpeta como proyecto Maven en Spring Boot Tools y usar como directorio de trabajo la carpeta de pom.xml para cargar .env. Resolución/compilación y arranque desde el IDE corresponden al usuario.

EUREKA_URL explícito prevalece sobre EUREKA_HOST/EUREKA_PORT. Se resuelven los nombres de registro anteriores; no hay respaldo a URLs físicas ni reintentos de operaciones. Usuarios debe estar disponible antes del bootstrap de Autenticación. Gateway no inicia ni espera indefinidamente a los proveedores. /actuator/health solo informa su propia salud, sin detalles o administración de rutas.

| Variable | Uso |
| --- | --- |
| SERVER_ADDRESS / SERVER_PORT | Escucha; local por defecto localhost:8080 |
| EUREKA_HOST / EUREKA_PORT / EUREKA_URL | Registro; configuración local localhost:9099 |
| CORS_ALLOWED_ORIGINS | Orígenes explícitos, sin comodines, para CORS con credenciales |
| GATEWAY_COOKIE_SECURE | true por defecto; false explícito en .env local HTTP, permitido solo con escucha loopback |
| GATEWAY_COOKIE_SAME_SITE | Lax local; admite Strict/Lax/None y rechaza None sin Secure |
| GATEWAY_CONNECT_TIMEOUT_MS | Espera de conexión al proveedor, también del adaptador de sesión |
| GATEWAY_RESPONSE_TIMEOUT | Espera de respuesta; no garantiza el tiempo total de una descarga |
| GATEWAY_MAX_REQUEST_SIZE | Límite Content-Length; los límites multipart del proveedor siguen siendo necesarios |

En HTTPS se usan __Host-eventoitch_session y __Host-eventoitch_csrf, HttpOnly, Secure, Path=/ y sin Domain. Para HTTP local se usan nombres separados con sufijo _local. El arranque rechaza cookies sin Secure si SERVER_ADDRESS no es localhost/127.0.0.1/::1. Antes de entrega configurar Secure=true y servir HTTPS mediante hosting/reverse proxy, sin desactivar esta protección para escuchar en red.

El frontend usa el proxy Vite /backend en desarrollo y preview; conservar localhost de forma consistente en la dirección del navegador. En entrega, servir los estáticos y /backend bajo el mismo origen HTTPS. Para orígenes distintos, declarar el origen exacto, revisar SameSite y mantener credenciales/CSRF. Gateway no sirve React ni configura certificados. CORS se comprueba en Gateway; Origin no se reenvía a los proveedores, cuyas configuraciones no se modificaron.

## Rendimiento y comprobaciones pendientes

Se mantienen conexiones reactivas, respuestas API no-store, sin caché de respuestas autenticadas ni filtros que acumulen PDF/fotos. No se agregó retry y se deshabilitó el retry de LoadBalancer. Un timeout no demuestra que una mutación no se haya aplicado. El Gateway no garantiza una mejora Lighthouse y agrega un salto de red.

Documentación consolidada: [estado actual](../../docs/estado_actual.md), [decisiones](../../docs/decisiones.md), [configuración](../../docs/configuracion.md) y [pendientes](../../docs/pendientes.md). El verificador puntual y los planes anteriores fueron retirados en la limpieza documental; la evidencia conservada no equivale a una validación completa de Gateway.

Pendiente tras arranque manual y autorización: importación/compilación, resolución Eureka, cookies, login/recarga/logout, CSRF y origen, revocación, roles/propiedad, CORS, multipart/PDF y fallos de proveedor. La evidencia anterior de servicios directos no valida este Gateway.

Referencias: [CSRF WebFlux](https://docs.spring.io/spring-security/reference/reactive/exploits/csrf.html), [rutas Gateway](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/fluent-java-routes-api.html), [Jackson en Boot 4](https://docs.spring.io/spring-boot/reference/features/json.html).
