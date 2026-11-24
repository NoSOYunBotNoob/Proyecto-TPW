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

Los IDs corresponden a registros existentes en los microservicios. No se crean interfaces para eventos, espacios o usuarios de otros integrantes. Los resultados detallados se muestran en fichas y tablas con etiquetas legibles, fechas en español, horarios sin segundos y estados traducidos. Los campos internos, hashes e imágenes base64 no se muestran como texto. Los formularios sólo envían campos editables, sin IDs generados ni campos históricos. Inscripciones y QR muestran páginas de 20 registros. Agenda consulta el conjunto filtrado y pagina localmente de 15 en 15; sus contadores representan todos los resultados de la consulta. Para grandes volúmenes conviene aplicar filtros antes de consultar.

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

El panel permite combinar nombres de evento y espacio, estado de agenda y sesión, día o rango de fechas y hora puntual o intervalo. Más filtros incluye folios, publicación e inscripción abierta. Buscar aplica todas las combinaciones; Limpiar restablece la consulta y las etiquetas permiten quitar filtros individuales. Los filtros temporales y de estado se aplican sobre la misma sesión efectiva, igual que en el backend.

Las agendas se muestran como fichas y pueden ordenarse por fecha, folio, evento o estado. Ver sesiones abre un panel lateral con todas las sesiones de esa agenda y filtros independientes por fecha y estado. Ver sesiones de la búsqueda muestra únicamente las sesiones que coinciden con la consulta principal. Detalle abre otro contenido del panel lateral, sin desplazar la página. Modificar sesión y Cancelar sesión abren el formulario o la confirmación con los datos de la ficha; la revisión se envía automáticamente para detectar cambios concurrentes. Las operaciones de disponibilidad y clima se agrupan en paneles desplegables.

Crear agenda abre un formulario modal dividido en evento y espacio, fechas y horario, y publicación e inscripciones. El evento queda bloqueado al editar porque el backend no permite cambiarlo.

## Nombres y paneles laterales

Las columnas y fichas de evento, espacio y estudiante muestran su título o nombre completo. Los IDs se conservan en formularios y peticiones. Los nombres se consultan con el JWT de la cuenta mediante GET /api/evento/{id}, GET /api/espacio/{id} y GET /api/estudiantes/{id}. Para una cuenta de estudiante se permite consultar su propio perfil con /api/estudiantes/me; su identidad se verifica antes de asociar el nombre. No se usan credenciales de servicio ni rutas internas.

Las tres direcciones adicionales están en shared/apis.config.mjs y se resuelven por Eureka: eventoitch-eventos (respaldo 8083), eventoitch-espacios (8082) y eventoitch-usuarios (7071). Reiniciar Vite tras cambiar la configuración. Deben estar iniciados esos servicios para consultar sus nombres. El proxy sólo admite GET a las rutas públicas de consulta indicadas para esos tres servicios. No se cambiaron sus interfaces ni sus permisos.

La caché de nombres es en memoria, se comparte entre las fichas visibles y se renueva al cambiar de cuenta. Si la cuenta no puede consultar un nombre o el servicio no responde, se muestra Nombre no disponible; no se inventan nombres ni se sustituye una persona por otra.

Detalle en Inscripciones y QR abre un panel lateral con carga y errores propios. Los paneles se pueden cerrar con su botón, Escape o al pulsar fuera; conservan el foco y no desplazan al usuario al pie de la página.
