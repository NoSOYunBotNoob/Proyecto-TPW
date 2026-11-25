## Inscripciones por agenda

La regla vigente permite varias agendas del mismo evento para el estudiante,
siempre que sus sesiones no se empalmen. La unicidad es por agenda y estudiante.
El índice de MySQL se actualiza automáticamente al iniciar esta versión;
no hace falta ejecutar la migración SQL manualmente.
Consultar [INSCRIPCIONES-POR-AGENDA.md](INSCRIPCIONES-POR-AGENDA.md) para las
reglas, consultas e integracion actualizadas. Las notas historicas siguientes
pueden describir contratos anteriores.

## Ejecutar esta copia con Railway

Configura `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` con la conexión de MySQL
del responsable de este servicio en Railway. Son valores explícitos del
`.env` privado; no hay un host ni credenciales predeterminados. Al arrancar,
Hibernate valida que las tablas propias ya existan.

Las consultas a Eventos, Espacios y Usuarios que necesita cada copia se hacen
por JDBC en sus esquemas del mismo servidor. El usuario de MySQL debe tener
permiso de lectura en los esquemas consultados.

Para el flujo entre las tres copias, inicia Eureka (por defecto en el puerto
9099), Inscripciones2 (9091), Agenda2 (9092) y Qr2 (9093). Agenda2 y Qr2 se
comunican con las otras copias por sus nombres con sufijo `2`. Si ejecutas
las versiones originales al mismo tiempo, configura puertos distintos.

Antes de arrancar estas copias, aplica la migración
`Migracion_Agendas_Inscripciones_Qr2.sql` en MySQL con los servicios detenidos.
Revisa duplicados de asistencia antes de aplicar el índice único. La cuenta
debe poder consultar las tablas de Agenda e Inscripciones de la misma
instancia y Qr2 necesita permisos de lectura, inserción y actualización en
`asistencia_db.asistencia`.

Para probar el flujo, usa las colecciones Postman de las copias.

1. Crea una reserva en Agenda2 con `publicada: true`,
   `inscripcionInicio` e `inscripcionFin` en hora de Ciudad de México.
   Usa el `id` devuelto como `agendaId` en las siguientes solicitudes.
2. Envía `agendaId` y `estudianteId` a `POST /api/inscripciones`. El cupo
   por agenda sale de cupoMaximo del evento. Las inscripciones
   históricas sin agenda requieren asignación explícita; puedes asignarla
   con `PUT /api/inscripciones/{id}` mientras la agenda esté abierta,
   siempre que el horario sea compatible.
3. Consulta `GET /api/qr/agendas/{agendaId}`. Si todavía no existe el QR,
   créalo con `POST /api/qr` enviando `agendaId` y `fechaEvento`.
   Los QR históricos sin agenda requieren regeneración.
4. Escanea durante el horario de la sesión. Repite el escaneo para
   comprobar que conserva la asistencia y devuelve `registradaAhora: false`.

## Referencia de la versión original

Los perfiles `soporte` y `equipo` descritos en las notas históricas ya no
forman parte de esta copia.

# Inscripciones: uso local e integracion
Se agregaron InscripcionDto, InscripcionMapper.toDto/toEntity, InscripcionService, InscripcionServiceImp, InscripcionController y manejo centralizado de errores.

## Arranque
1. Iniciar MySQL y crear la base eiinscripciones. Ajustar credenciales en application.properties.
2. Ejecutar EurekaServer (puerto 9099).
3. Iniciar Eventos, Usuarios y Espacios, o simuladores HTTP con los contratos siguientes.
4. En eventoitchInscripciones ejecutar .\mvnw.cmd spring-boot:run (puerto 9091).
5. Revisar http://localhost:9099 para comprobar el registro.

Feign usa Eureka cuando las URL estan vacias. Los nombres propuestos son eventos, usuarios y espacios; deben coincidir con spring.application.name de cada servicio. Variables EVENTOS_SERVICE, USUARIOS_SERVICE y ESPACIOS_SERVICE permiten cambiarlos. EUREKA_URL permite usar el servidor del equipo.

Para conectar directamente con servicios locales o simuladores, configurar EVENTOS_URL, USUARIOS_URL y ESPACIOS_URL con su URL base. Esto evita el descubrimiento para esos clientes. No se omiten las validaciones cuando un servicio esta apagado.

## Contratos PROPUESTOS: confirmar con el equipo
Respuestas JSON directas (sin envoltorio):
- GET /api/eventos/{id}: {"id":1,"espacioId":3,"activo":true}
- GET /api/usuarios/{id}: {"id":2,"rol":"ESTUDIANTE","activo":true}
- GET /api/espacios/{id}: {"id":3,"estado":"DISPONIBLE","estatus":1}

Los campos adicionales del servicio remoto se ignoran. Los campos necesarios ausentes o incompatibles producen 502. Si cambian nombres, tipos o envoltorios, ajustar los records y la validacion de los clientes. Las rutas base se ajustan con microservicios.eventos.endpoint, microservicios.usuarios.endpoint y microservicios.espacios.endpoint.

La entidad de Espacios de la imagen define estatus numerico (1 activo, 0 inactivo) y estado DISPONIBLE/MANTENIMIENTO. El campo activo de Eventos y Usuarios es una propuesta pendiente.

## Postman
Importar Inscripciones.postman_collection.json. baseUrl=http://localhost:9091; inscripcionId se guarda automaticamente al crear.
POST y PUT usan Content-Type: application/json:
```json
{"eventoId":1,"estudianteId":2,"estado":"INSCRITO"}
```
No enviar id, fechas ni campos de borrado; los administra el servidor. Estado omitido: INSCRITO al crear, conserva el estado actual al actualizar.

| Metodo | Ruta | Respuesta |
|---|---|---|
| GET | /api/inscripciones | 200 lista |
| GET | /api/inscripciones/{id} | 200 o 404 |
| POST | /api/inscripciones | 201 y Location |
| PUT | /api/inscripciones/{id} | 200 |
| DELETE | /api/inscripciones/{id} | 204, borrado logico |

PUT solo cambia estado; evento y estudiante son inmutables. CANCELADO libera cupo y se permite aunque los servicios externos esten caidos. EN_LISTA_ESPERA no consume cupo; su promocion a INSCRITO vuelve a validar disponibilidad. DELETE no necesita los servicios externos.
Una inscripcion existente no se duplica: devuelve 409; usar PUT para reactivar una cancelada. POST de una pareja eliminada restaura la misma fila y conserva la fecha original, conforme a la restriccion UNIQUE existente.

## Errores
Formato JSON: timestamp, status, mensaje, ruta, errores.
- 400: IDs no positivos, campos obligatorios ausentes, JSON incorrecto, estado invalido, campos administrados por el servidor o cambio de evento/estudiante.
- 404: inscripcion inexistente o eliminada.
- 409: duplicado, evento inactivo, espacio no disponible, sin cupo o conflicto concurrente.
- 422: evento/usuario/espacio inexistente (404 remoto), usuario inactivo o rol distinto de ESTUDIANTE.
- 502: contrato externo incompatible o error HTTP remoto distinto de indisponibilidad.
- 503: servicio sin instancia, conexion rechazada, timeout o fallo de base de datos.
- 500: error inesperado, con detalle en el log del servidor.

## Cupos y limites de integracion
Cupos por agenda = cupoMaximo del evento menos inscripciones INSCRITO no eliminadas para esa agenda. Cada agenda tiene su propia cola y posiciones de espera. Canceladas y lista de espera no cuentan.
Crear y actualizar usan transacciones SERIALIZABLE: en MySQL/InnoDB, las lecturas de inscripciones y el conteo se protegen frente a escrituras concurrentes; un conflicto puede devolver 409 y debe reintentarse tras consultar el estado.
Esto no reserva atomicamente capacidad en el servicio Espacios ni coordina cambios remotos de capacidad o eventos simultaneos en un mismo recinto. El equipo debe definir reserva por evento/horario y, si corresponde, un endpoint remoto de reserva atomica. La imagen no proporciona ese contrato.
No hay autenticacion/autorizacion implementada; estas rutas requieren definir seguridad antes de exponerlas fuera del entorno de desarrollo.

## Pruebas
.\mvnw.cmd test
Las pruebas usan H2 para comprobar el contexto JPA/Feign y mocks para validar las reglas del servicio. No requieren MySQL ni Eureka; no sustituyen las pruebas de integracion con los microservicios reales ni una prueba concurrente con MySQL.
Dependencias: Spring Cloud 2025.1.3, la misma version que el proyecto Eureka existente. Configuracion Feign basada en https://docs.spring.io/spring-cloud-openfeign/reference/5.1/spring-cloud-openfeign.html

### Ajustes de cupo y espera manual
El conciliador revisa eventos con inscritos o lista de espera cada 10 segundos (configurable con `app.espera.intervalo-ms`). Si baja el cupoMaximo, conserva los inscritos mas antiguos por fecha de inscripcion e ID y pasa el excedente a EN_LISTA_ESPERA. Si aumenta, promueve la cola hasta completar el cupo, respetando las validaciones de agenda y horario.
Un PUT explicito a EN_LISTA_ESPERA conserva esa decision administrativa: no se promueve automaticamente. Para volver a la promocion por cupo debe solicitarse INSCRITO. El inicializador agrega la columna espera_manual con valor false antes de validar el esquema existente.