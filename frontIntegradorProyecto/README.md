# Frontend unificado de EventoITCH

Preparación para Vercel: [VERCEL.md](VERCEL.md). `vercel.json` configura el proxy de `/backend` al Gateway HTTPS de Railway y las rutas React; no requiere variables de producción del backend en el frontend.

Aplicación React + Vite basada en frontIntegradorProyecto, con el tema de interfaces y entrada por Gateway. Las tres partes están implementadas en fuente; la aceptación funcional/visual y las mediciones permanecen pendientes. Se corrigió el import ambiguo de Names que provocaba la pantalla en blanco. No se presenta la revisión estática como funcionamiento probado.

## Cobertura actual

| Sección | Ruta |
| --- | --- |
| Perfil y solicitudes propias | /perfil |
| Usuarios y alta administrativa | /usuarios, /registrousuario, /editusuario/:id |
| Credenciales y aprobaciones | /autenticaciones, /registroautenticacion, /editautenticacion/:id |
| Eventos y ficha contextual | /eventos, /eventos/:id |
| Categorías | /categorias |
| Espacios y tipos | /espacios, /tipos-espacio |
| Agenda y sesiones | /agenda |
| Inscripciones | /inscripciones |
| Códigos QR | /qr |
| Asistencia | /asistencia |
| Constancias | /constancias |
| Notificaciones | /notificaciones |
| Clima | /clima |
| Reportes | /reportes |

Las opciones dependen de aprobación, roles acumulados y responsabilidad conocida. La autoridad de permisos/propiedad sigue en el backend. No hay registro público, asignación arbitraria de roles ni alta de administradores por el formulario. Los casos pendientes de participación docente/invitada y cupo/Reportes siguen aplazados.

El alta distingue persona general/invitada, estudiante y docente, utiliza número de control/RFC y foto multipart y permite continuar con credenciales sin duplicar una persona guardada. Cuenta y solicitud de organizador tienen aprobaciones separadas. Cuando el organizador no tiene acceso al catálogo de personas se utilizan las inscripciones y los folios autorizados, sin inventar nombres ni usar endpoints internos.

## Sesión y organización

Una sesión cookie/CSRF de Gateway, sin JWT leído o almacenado por React; restauración por /backend/sesion/me, logout real y expiración. HttpClient cancela/descarta respuestas de cuentas anteriores. Las vistas de Agenda/Inscripciones/QR provienen de interfaces, adaptadas al contexto común y a los permisos actuales; no incorporan sus servidores o acceso manual mediante tokens.

Los componentes usan servicios de dominio y la misma hoja de tema. La ficha del evento lleva su contexto a los demás módulos. PDF, QR y fotografías se obtienen autenticados como blobs y liberan sus URL. La cámara se cierra al abandonar la herramienta.

Los otros proyectos de cfront se conservan como referencia. La aplicación integrada que debe usarse para la primera versión es esta carpeta; no se requieren los otros servidores Vite.

## Configuración para el arranque manual posterior

El cliente utiliza /backend en el mismo origen. GATEWAY_PROXY_TARGET configura únicamente el servidor Vite; hay plantilla hacia http://localhost:8080. Para Vercel, `vercel.json` define el destino HTTPS del Gateway de Railway y el respaldo de las rutas React a index.html. Su funcionamiento en producción sigue pendiente de validación.

El usuario inicia manualmente servicios/Gateway y Vite desde su IDE/terminal. Ejecutar `npm run revisar:local` para revisar fuentes, contratos y preparación sin iniciar aplicaciones; después `npm run dev` y abrir http://localhost:5173. Preview usa 5273 con el mismo proxy y requiere build actualizado preparado manualmente por el usuario. No iniciar la antigua Agenda de interfaces simultáneamente en 5173. Seguir la [guía local completa](../../docs/guia_pruebas_front_local.md), que incluye orden de arranque, diagnóstico y recorridos.

Mantener localhost de forma consistente, sin intercambiarlo con 127.0.0.1 durante una sesión. La cookie sin Secure se permite solo en el entorno HTTP loopback explícito del Gateway; la entrega requiere HTTPS y Secure=true.

Para otra PC en la red, Vite escucha en `0.0.0.0` (configurable con `FRONT_HOST`). Reiniciar manualmente Vite y abrir `http://IP_DE_ESTA_PC:5173` desde la otra máquina. El Gateway y `GATEWAY_PROXY_TARGET` conservan localhost en la anfitriona. Si no conecta, revisar el permiso de Node.js/Vite en el firewall de red privada y el aislamiento del Wi-Fi. Ver [acceso LAN y limitación de cámara por HTTP](../../docs/guia_pruebas_front_local.md).

## Evidencia estática

ESLint local sobre src y vite.config.js pasa sin errores/advertencias. Los verificadores de docs/herramientas leen fuentes y AST: 76 fuentes, 262 importaciones locales y 15 dinámicas, tema igual a interfaces, 13 módulos con ruta/navegación e inventario de referencia de 122 contratos contrastados. Rechazan imports ambiguos y diferencias de mayúsculas. No ejecutan la aplicación.

Los [ajustes de experiencia](../../docs/análisis/ajustes_experiencia_front.md) incorporan navegación por categorías, mensajes sencillos, participación del estudiante desde tarjetas y errores de Agenda durante la edición. La gestión del estudiante organizador se abre mediante un modo separado; no amplía permisos. La aceptación visual/funcional sigue pendiente.

La [primera versión del recorrido guiado](../../docs/análisis/recorrido_estudiante_front.md) centraliza al estudiante sin rol organizador en Mi participación: inscripción, próxima sesión, asistencia QR durante el horario y constancia emitida por el organizador. El menú de ese perfil ya no muestra Gestión y recursos. La emisión y los permisos HTTP del backend no cambiaron; falta aceptación visual/funcional.

No se ejecutaron compilaciones, builds, suites de pruebas, Java, SQL, servicios o HTTP al sistema desde Codex. No hay evidencia visual, funcional o Lighthouse del frontend unificado todavía. Las optimizaciones de consultas/caché por sesión y renderizado están descritas en la tercera parte; las mejoras cuantitativas requieren medición.

Detalles: [plan](../../docs/plan_integracion_frontend.md), [primera parte](../../docs/análisis/implementacion_front_parte1.md), [segunda parte](../../docs/análisis/implementacion_front_parte2.md) y [tercera parte](../../docs/análisis/implementacion_front_parte3.md).
