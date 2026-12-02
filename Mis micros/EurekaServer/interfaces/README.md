# Interfaces EventoITCH

Tres proyectos React + Vite independientes en un workspace npm: `agenda`, `inscripciones` y `qr`. Requieren Node.js 22.12 o superior y npm. No se modificaron microservicios de compañeros.

## Inicio local

Desde esta carpeta:

```powershell
npm install
npm run dev:agenda
# Otra terminal, misma carpeta:
npm run dev:inscripciones
# Otra terminal, misma carpeta:
npm run dev:qr
```

Abrir Agenda en http://localhost:5173, Inscripciones en http://localhost:5174 y QR en http://localhost:5175. Los puertos son estrictos para evitar cambios silenciosos. También se puede ejecutar `npm run dev` dentro de cada proyecto.

Iniciar Eureka, autenticación, bases de datos y los servicios involucrados. Introducir en cada aplicación un JWT de usuario obtenido con el flujo de autenticación existente (no un token de servicio). Se conserva en sessionStorage de esa pestaña; cerrar sesión lo elimina. La autorización y la propiedad de los registros siguen siendo verificadas por el backend. Un 401 pide renovar el token y un 403 indica falta de permisos. El cliente muestra acciones administrativas; el servidor decide cuáles puede ejecutar la cuenta.

## Direcciones compartidas y Eureka

Editar únicamente `shared/apis.config.mjs` y reiniciar los servidores Vite. Contiene la dirección de Eureka, los nombres de registro y las direcciones locales de respaldo. `discovery: false` permite conexión por direcciones fijas. El navegador solicita `/backend/{servicio}/api/...`; el servidor Vite consulta Eureka, selecciona una instancia UP y reenvía la petición con su JWT. El registro se consulta desde Node, evitando exponerlo al navegador o necesitar CORS en Eureka. Las instancias resueltas se almacenan 15 segundos. Si el registro no responde o no hay instancia UP se usa el respaldo local; no se repiten mutaciones fallidas.

El proxy funciona en desarrollo y en `vite preview`. Un build estático necesita un gateway o reverse proxy que atienda las mismas rutas `/backend/...` en producción; no contiene un servidor de descubrimiento ejecutable dentro del navegador. No se publicaron estos proyectos.

## Funciones

- Agenda: consulta, filtros, alta, edición y eliminación; disponibilidad; sesiones por evento, historial, reprogramación y suspensión; ubicación climática, evaluación, avisos y solicitudes QR pendientes.
- Inscripciones: consulta, filtros, alta, edición y eliminación; búsqueda por evento y estudiante. El servidor resuelve los cupos, los cruces y la lista de espera.
- QR: consulta, filtros, generación individual o por evento, edición, eliminación, imagen y descarga PNG; validación del token y lectura de imagen desde archivo o cámara del dispositivo compatible. La validación registra asistencia: usar datos reales sólo cuando corresponda.

Los IDs corresponden a registros existentes en los microservicios. No se crean interfaces para eventos, espacios o usuarios de otros integrantes. Los resultados detallados se muestran en fichas y tablas con etiquetas legibles, fechas en español, horarios sin segundos y estados traducidos. Los campos internos, hashes e imágenes base64 no se muestran como texto. Los formularios sólo envían campos editables, sin IDs generados ni campos históricos. Inscripciones y QR permiten elegir páginas de 10, 20 o 50 registros; sus contadores describen únicamente la página actual. Sus API devuelven listas sin total, por lo que una página completa permite intentar avanzar y una página vacía permite regresar. Agenda consulta el conjunto filtrado y pagina localmente de 15 en 15; sus contadores representan todos los resultados de la consulta. Para grandes volúmenes conviene aplicar filtros antes de consultar.

## Diseño para compartir con el equipo

Entregar `shared/eventoitch.css`. Cargar Bootstrap 5.3 primero y este archivo después:

```js
import 'bootstrap/dist/css/bootstrap.min.css';
import 'bootstrap/dist/js/bootstrap.bundle.min.js';
import './eventoitch.css';
```

Incluye variables de marca y estilos para botones y variantes, formularios, validación Bootstrap, tablas, tarjetas, navegación, paginación, badges, alertas, modales, offcanvas, dropdowns, acordeones, listas, progreso, spinners y toasts. Clases de aplicación: `ei-shell`, `ei-sidebar`, `ei-main`, `ei-topbar`, `ei-hero`, `ei-stat`, `ei-actions`, `ei-empty`, `ei-status`, `ei-status-danger` y `ei-dialog`. Adapta navegación a pantallas pequeñas, conserva foco visible y respeta movimiento reducido. Para componentes interactivos Bootstrap, seguir sus atributos `data-bs-*` y estructura accesible.

Referencias: [variables Bootstrap](https://getbootstrap.com/docs/5.3/customize/css-variables/) y [servidor Vite](https://vite.dev/config/server-options).

## CORS y validación

En los tres servicios propios se amplió el valor predeterminado de `CORS_ALLOWED_ORIGINS` en `SeguridadApi.java` para los puertos 5173–5175 y preview 5273–5275; también 127.0.0.1 en desarrollo. Si la variable existe en `.env` o en el entorno, prevalece sobre el valor predeterminado: agregar allí los orígenes deseados. Reiniciar los microservicios. No se habilitaron comodines ni se retiraron permisos JWT.

```powershell
npm test
npm run build
# Ver un build (también dispone del puente de API local):
npm run preview -w agenda
```

Preview: puertos 5273, 5274 y 5275. Los enlaces de navegación apuntan a los servidores de desarrollo 5173–5175. Para producción centralizar enlaces de navegación según el despliegue.

## Consulta de agendas y sesiones

El panel permite combinar nombres de evento y espacio, estado de agenda y sesión, día o rango de fechas y hora puntual o intervalo. Más filtros incluye horario, folios, publicación e inscripción abierta. Los accesos Hoy y Próximos 7 días preparan la fecha local (siete días incluyendo hoy); Buscar aplica la selección. Limpiar restablece la consulta y las etiquetas permiten quitar condiciones. Cada intervalo se presenta como una sola etiqueta y se elimina completo. Los filtros temporales y de estado se aplican sobre la misma sesión efectiva, igual que en el backend.

Las agendas se muestran como fichas y pueden ordenarse por fecha, folio, evento o estado. Ver sesiones abre un panel lateral con todas las sesiones de esa agenda y filtros independientes por fecha y estado. Ver sesiones de la búsqueda muestra únicamente las sesiones que coinciden con la consulta principal. Detalle abre otro contenido del panel lateral, sin desplazar la página. Modificar sesión y Cancelar sesión abren el formulario o la confirmación con los datos de la ficha; la revisión se envía automáticamente para detectar cambios concurrentes. Las operaciones de disponibilidad y clima se agrupan en paneles desplegables.

Crear agenda abre un formulario modal dividido en evento y espacio, fechas y horario, y publicación e inscripciones. El evento queda bloqueado al editar porque el backend no permite cambiarlo.

## Nombres y paneles laterales

Las columnas y fichas de evento, espacio y estudiante muestran su título o nombre completo. Los IDs se conservan en formularios y peticiones. Los nombres se consultan con el JWT de la cuenta mediante GET /api/evento/{id}, GET /api/espacio/{id} y GET /api/estudiantes/{id}. Para una cuenta de estudiante se permite consultar su propio perfil con /api/estudiantes/me; su identidad se verifica antes de asociar el nombre. No se usan credenciales de servicio ni rutas internas.

Las tres direcciones adicionales están en shared/apis.config.mjs y se resuelven por Eureka: eventoitch-eventos (respaldo 8083), eventoitch-espacios (8082) y eventoitch-usuarios (7071). Reiniciar Vite tras cambiar la configuración. Deben estar iniciados esos servicios para consultar sus nombres. El proxy sólo admite GET a las rutas públicas de consulta indicadas para esos tres servicios. No se cambiaron sus interfaces ni sus permisos.

La caché de nombres es en memoria, se comparte entre las fichas visibles y se renueva al cambiar de cuenta. Si la cuenta no puede consultar un nombre o el servicio no responde, se muestra Nombre no disponible; no se inventan nombres ni se sustituye una persona por otra.

Detalle en Inscripciones y QR abre un panel lateral con carga y errores propios. Los paneles se pueden cerrar con su botón, Escape o al pulsar fuera; conservan el foco y no desplazan al usuario al pie de la página.

## Organización de las interfaces

La búsqueda distingue los valores que estás preparando de los filtros aplicados. Un aviso indica cambios pendientes; quitar una etiqueta conserva lo que hayas escrito en los otros campos. Los filtros vacíos no se envían. Los filtros y la página se conservan al abrir las herramientas del módulo y se restablecen al cambiar de cuenta.

Inscripciones muestra evento y estado como filtros principales, y agenda y estudiante en Más filtros. QR muestra evento y fecha de sesión, con agenda en Más filtros. Al introducir un folio de evento o estudiante se consulta su nombre con los permisos de la cuenta. Estas API sólo admiten folios para esas relaciones; no se ofrece una búsqueda por nombre que el servidor no pueda cumplir.

Los resultados de Inscripciones y QR pueden verse en tabla o tarjetas. En pantallas menores de 768 px se usan tarjetas para facilitar la lectura. El detalle reúne la edición y la eliminación con confirmación, y el código QR se abre en un panel con carga, reintento y descarga PNG. Los errores de consulta ofrecen reintentar; los resultados vacíos permiten quitar filtros o crear el primer registro.

Las herramientas de Agenda se separan en Disponibilidad, Clima y Seguimiento. QR separa Escanear imagen, Usar token QR y Generar por evento. Cada tarea muestra únicamente sus formularios. Consulta individual de Inscripciones utiliza GET /api/inscripciones/buscar.

Los componentes compartidos están en `shared/Filters.jsx`, `shared/RecordsWorkspace.jsx` y `shared/Tools.jsx`; la composición de condiciones y las fechas rápidas se encuentran en `shared/filters.mjs`. Se conservan Bootstrap y la paleta verde institucional, con estados diferenciados, foco visible, agrupaciones de campos e instrucciones asociadas a los controles.

La agrupación de filtros sigue [W3C WAI: Grouping Controls](https://www.w3.org/WAI/tutorials/forms/grouping/). Las tablas conservan las [pautas de Bootstrap para tablas adaptables](https://getbootstrap.com/docs/5.3/content/tables/).

## Formularios locales por nombres

Los formularios de Agenda, Inscripciones y QR usan catálogos con el JWT de la cuenta. Agenda obtiene el espacio del evento; Inscripciones deja el estado al backend; QR permite seleccionar evento, agenda y sesión. Al cambiar de evento se limpia la agenda y la fecha anteriores. La búsqueda filtra los nombres devueltos por los servicios; no inventa registros cuando un catálogo está vacío o inaccesible.

Reiniciar Vite para cargar las nuevas rutas GET de catálogo del proxy. Desde interfaces, abrir terminales separadas y ejecutar npm run dev:agenda, npm run dev:inscripciones y npm run dev:qr. Puertos 5173, 5174 y 5175. Los servicios locales deben estar activos: Eureka 9099, Autenticación 7072, Usuarios 7071, Eventos 8083, Espacios 8082 y los backends propios 9092/9091/9093. Los .env de los backends propios se ajustaron a localhost; si un compañero ejecuta un servicio en otro equipo, sustituir su dirección local por la IP real accesible.

Las pruebas de verificar-formularios.cjs utilizan catálogos simulados y no llaman a Azure ni modifican bases reales. Los cambios no se copiaron a los paquetes de nube ni se desplegaron. Un 500 real requiere revisar la traza del backend: los fallos de consulta remota ya tienen tratamiento 502/503, pero también pueden fallar la obtención de JWKS y la validación del JWT antes del controlador. El formulario de conexión de React guarda el token; no verifica por sí mismo que el backend lo acepte.

Para iniciar las tres interfaces desde una sola terminal: npm run dev. Ctrl+C detiene las tres. Si un puerto está ocupado, se informa el error y se cierran los servidores iniciados por ese comando.

Orden de resultados: Agenda permite fecha ascendente y descendente. Inscripciones utiliza un selector sobre los resultados: React consulta las inscripciones filtradas sin paginar, ordena por fecha de inscripción y después pagina localmente. No utiliza flechas ni el parámetro ordenFecha del backend. Esto permite probarlo con el backend actual; la consulta trae todos los registros filtrados.

QR también incluye el selector Fecha ascendente/descendente, referido a la fecha de la sesión (fechaEvento). Consulta el conjunto filtrado sin paginación del servidor y lo ordena antes de paginar en React, tanto para tabla como para tarjetas. Las fechas ausentes van al final.

Orden inicial de las búsquedas: fecha descendente en Agenda, Inscripciones y QR; las sesiones de Agenda también se muestran de la fecha más reciente a la más antigua. Los selectores permiten cambiar a ascendente. Al entrar de nuevo o recargar la aplicación se vuelve al predeterminado descendente.

## Perfiles, sesiones sin inscritos y cámara

La interfaz utiliza los roles del JWT para presentar las acciones; las API siguen verificando la firma, los permisos y la propiedad de cada inscripción. Administrador, docente y organizador gestionan agendas, inscripciones y QR. El estudiante consulta Agenda, crea y consulta sus propias inscripciones y puede cancelarlas según las restricciones del backend. En QR solo registra su asistencia por cámara, imagen o token; no consulta ni genera los códigos administrativos. El estudiante se obtiene de usuarioId del JWT, aparece de solo lectura y no se consulta el catálogo de otros alumnos.

En Modificar sesión, una sesión ya iniciada puede reprogramarse si su agenda nunca tuvo registros de inscripción. Inscripciones comprueba esta condición bajo el mismo cerrojo de admisiones y comunica el resultado a la ruta interna protegida de Agenda. Los registros cancelados o eliminados también conservan el historial; una consulta fallida no autoriza el cambio. La nueva fecha y hora de inicio deben ser futuras. La edición global del rango de una agenda y la cancelación conservan sus restricciones anteriores.

Reiniciar los backends locales Agenda e Inscripciones para aplicar esta coordinación y recargar las interfaces. No se desplegaron estos cambios en Azure.

En Asistencia y generación, abrir la cámara, permitir su uso, enfocar el QR y pulsar Capturar y registrar asistencia. La captura se envía al lector del backend mediante /api/qr/escanear. Se puede subir una imagen o utilizar el token como alternativas. La cámara se cierra tras registrar correctamente la asistencia, al cerrarla manualmente o al salir de la herramienta. Requiere localhost o HTTPS; HTTP mediante una IP pública o de red local no permite abrirla. Ver [documentación de getUserMedia](https://developer.mozilla.org/en-US/docs/Web/API/MediaDevices/getUserMedia).

Verificación local: npm test, npm run build y node verificar-perfiles-camara.cjs. Esta última utiliza datos y cámara simulados para comprobar los tres perfiles en las tres apps, la identidad enviada al crear una inscripción, la captura y liberación de la cámara y la ausencia de consultas QR administrativas para estudiantes. No registra asistencias reales.

Actualización: el estudiante registra asistencia únicamente mediante la cámara. No se ofrecen carga de imágenes ni entrada de token QR para ese perfil. La API /api/qr/validar rechaza estudiantes; docentes y administradores conservan las alternativas. El endpoint de escaneo recibe una imagen capturada y no puede demostrar por sí mismo que provenga de una cámara física. Reiniciar QR para aplicar la restricción de API.
