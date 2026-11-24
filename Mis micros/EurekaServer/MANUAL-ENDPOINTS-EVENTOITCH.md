# Manual de uso de endpoints — EventoITCH

Versión revisada contra los controllers y servicios locales el 20 de octubre de 2026.

Este manual cubre **44 endpoints de negocio** de Agenda, Inscripciones, QR y Soporte, además de **2 consultas de diagnóstico de Eureka**. Describe el comportamiento implementado actualmente. Los ejemplos son ilustrativos: no se ejecutaron ni modificaron datos al preparar este documento.

## Índice

1. [Preparación y uso en Postman](#1-preparación-y-uso-en-postman)
2. [Soporte: Espacios, Usuarios, Eventos y Asistencia](#2-soporte)
3. [Inscripciones](#3-inscripciones)
4. [Agenda](#4-agenda)
5. [QR](#5-qr)
6. [Eureka](#6-eureka)
7. [Caso práctico completo](#7-caso-práctico-completo)
8. [Errores y diagnóstico](#8-errores-y-diagnóstico)
9. [Reglas y límites actuales](#9-reglas-y-límites-actuales)

## 1. Preparación y uso en Postman

| Servicio | Dirección local | Función |
|---|---|---|
| Soporte | http://localhost:9094 | Simula Eventos, Usuarios, Espacios y Asistencia. |
| Inscripciones | http://localhost:9091 | Registra estudiantes y controla cupos. |
| Agenda | http://localhost:9092 | Programa sesiones y evita traslapes de espacios. |
| QR | http://localhost:9093 | Genera códigos diarios y valida asistencia. |
| Eureka | http://localhost:9099 | Registro y descubrimiento de servicios. |

Inicia las bases de datos y las aplicaciones con su configuración local. Los perfiles locales de soporte utilizan direcciones directas de localhost para comunicar los servicios. Tener Eureka iniciado no sustituye iniciar los servicios que ejecutan cada operación.

En Postman puedes importar los archivos individuales de la subcarpeta **Individuales** de cada microservicio. Cada archivo contiene una sola petición. También puedes crear una petición manualmente copiando el método, URL y cuerpo de este manual.

Para POST y PUT selecciona **Body → raw → JSON** y usa el encabezado `Content-Type: application/json`. Para respuestas JSON usa `Accept: application/json`. GET y DELETE de este manual no necesitan cuerpo. El endpoint de imagen devuelve PNG.

Todos los ejemplos contienen valores explícitos. No usan variables ni archivo de entorno. Selecciona **No environment**.

### Identificadores y fechas

- En Soporte, los IDs de Espacios, Usuarios y Eventos se proporcionan manualmente. Se usa **10001** como ejemplo; si ya existe, consulta o actualiza ese registro, o elige otro ID libre.
- Inscripciones, Agenda y QR generan sus propios IDs. El **1** de las rutas del catálogo de endpoints es solo un ejemplo: sustitúyelo por el ID que recibiste.
- Una agenda ID 2, inscripción ID 3 y QR ID 7 pueden pertenecer al mismo evento ID 10001. Son identificadores distintos.
- Las fechas de ejemplo son **2026-10-20 a 2026-10-22**. Ajusta todos los valores relacionados si pruebas otro día.
- Las validaciones de QR y Asistencia usan la zona configurada `America/Mexico_City`. La entrada debe registrarse el día de la sesión y dentro del horario vigente.
- La hora inicial está incluida y la final excluida: con 09:00–11:00 puedes registrar a las 09:00 o 10:59, pero no a las 11:00.

### Códigos de éxito

| Código | Uso |
|---|---|
| 200 | Consulta, actualización, generación por evento y validación QR. También asistencia repetida. |
| 201 | Creación de registro; la respuesta suele incluir Location. Nueva asistencia directa en Soporte. |
| 204 | Eliminación o suspensión completada, sin cuerpo de respuesta. |

Un arreglo vacío `[]` en un listado normalmente significa que no hubo coincidencias. No significa que Postman no haya importado la petición.

## 2. Soporte

Permite trabajar localmente mientras los servicios de tus compañeros no están conectados. Los catálogos son una simulación mínima; no representan todos los atributos de los microservicios definitivos. Asistencia está implementada aquí temporalmente.

### Catálogo rápido

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/espacios` | Crear |
| GET | `/api/espacios` | Listar |
| GET | `/api/espacios/10001` | Obtener |
| PUT | `/api/espacios/10001` | Actualizar |
| DELETE | `/api/espacios/10001` | Eliminar |
| POST | `/api/usuarios` | Crear |
| GET | `/api/usuarios` | Listar |
| GET | `/api/usuarios/10001` | Obtener |
| PUT | `/api/usuarios/10001` | Actualizar |
| DELETE | `/api/usuarios/10001` | Eliminar |
| POST | `/api/eventos` | Crear |
| GET | `/api/eventos` | Listar |
| GET | `/api/eventos/10001` | Obtener |
| PUT | `/api/eventos/10001` | Actualizar |
| DELETE | `/api/eventos/10001` | Eliminar |
| POST | `/api/asistencias` | Registrar asistencia manual |
| GET | `/api/asistencias` | Listar asistencias filtradas |
| GET | `/api/asistencias/resumen` | Consultar resumen |

### Uso de cada endpoint

#### 1. Crear espacio

**Función:** Devuelve 201. El id es manual y positivo; si ya existe devuelve 409.

**Uso práctico:** estado admite DISPONIBLE o MANTENIMIENTO; estatus admite 1 o 0; capacidad debe ser cero o mayor. Un espacio con capacidad cero no admite inscripciones confirmadas.

```http
POST http://localhost:9094/api/espacios
```

**Body → raw → JSON:**

```json
{
  "id": 10001,
  "nombre": "Aula 1 R1 - prueba Postman",
  "capacidad": 30,
  "estado": "DISPONIBLE",
  "estatus": 1
}
```

#### 2. Listar espacios

**Función:** Devuelve 200. La búsqueda por ID devuelve 404 si no existe. Los listados de catálogo pueden incluir registros inactivos.

**Uso práctico:** estado admite DISPONIBLE o MANTENIMIENTO; estatus admite 1 o 0; capacidad debe ser cero o mayor. Un espacio con capacidad cero no admite inscripciones confirmadas.

```http
GET http://localhost:9094/api/espacios
```

#### 3. Obtener espacio

**Función:** Devuelve 200. La búsqueda por ID devuelve 404 si no existe. Los listados de catálogo pueden incluir registros inactivos.

**Uso práctico:** estado admite DISPONIBLE o MANTENIMIENTO; estatus admite 1 o 0; capacidad debe ser cero o mayor. Un espacio con capacidad cero no admite inscripciones confirmadas.

```http
GET http://localhost:9094/api/espacios/10001
```

#### 4. Actualizar espacio

**Función:** Devuelve 200. Envía el objeto completo; id del cuerpo y de la ruta deben coincidir. No es una actualización parcial.

**Uso práctico:** estado admite DISPONIBLE o MANTENIMIENTO; estatus admite 1 o 0; capacidad debe ser cero o mayor. Un espacio con capacidad cero no admite inscripciones confirmadas.

```http
PUT http://localhost:9094/api/espacios/10001
```

**Body → raw → JSON:**

```json
{
  "id": 10001,
  "nombre": "Aula 1 R1 - prueba Postman",
  "capacidad": 30,
  "estado": "DISPONIBLE",
  "estatus": 1
}
```

#### 5. Eliminar espacio

**Función:** Devuelve 204. La eliminación de estos catálogos de Soporte es física.

**Uso práctico:** Para eliminar un espacio elimina o reasigna primero sus eventos; de lo contrario devuelve 409. No se borran automáticamente referencias ni datos históricos de los otros microservicios.

```http
DELETE http://localhost:9094/api/espacios/10001
```

#### 6. Crear usuario

**Función:** Devuelve 201. El id es manual y positivo; si ya existe devuelve 409.

**Uso práctico:** Para inscribir y registrar asistencia, rol debe ser ESTUDIANTE y activo true. El catálogo permite almacenar otros roles para simular casos de rechazo.

```http
POST http://localhost:9094/api/usuarios
```

**Body → raw → JSON:**

```json
{
  "id": 10001,
  "nombre": "Estudiante de prueba Postman",
  "rol": "ESTUDIANTE",
  "activo": true
}
```

#### 7. Listar usuarios

**Función:** Devuelve 200. La búsqueda por ID devuelve 404 si no existe. Los listados de catálogo pueden incluir registros inactivos.

**Uso práctico:** Para inscribir y registrar asistencia, rol debe ser ESTUDIANTE y activo true. El catálogo permite almacenar otros roles para simular casos de rechazo.

```http
GET http://localhost:9094/api/usuarios
```

#### 8. Obtener usuario

**Función:** Devuelve 200. La búsqueda por ID devuelve 404 si no existe. Los listados de catálogo pueden incluir registros inactivos.

**Uso práctico:** Para inscribir y registrar asistencia, rol debe ser ESTUDIANTE y activo true. El catálogo permite almacenar otros roles para simular casos de rechazo.

```http
GET http://localhost:9094/api/usuarios/10001
```

#### 9. Actualizar usuario

**Función:** Devuelve 200. Envía el objeto completo; id del cuerpo y de la ruta deben coincidir. No es una actualización parcial.

**Uso práctico:** Para inscribir y registrar asistencia, rol debe ser ESTUDIANTE y activo true. El catálogo permite almacenar otros roles para simular casos de rechazo.

```http
PUT http://localhost:9094/api/usuarios/10001
```

**Body → raw → JSON:**

```json
{
  "id": 10001,
  "nombre": "Estudiante de prueba Postman",
  "rol": "ESTUDIANTE",
  "activo": true
}
```

#### 10. Eliminar usuario

**Función:** Devuelve 204. La eliminación de estos catálogos de Soporte es física.

**Uso práctico:** Para eliminar un espacio elimina o reasigna primero sus eventos; de lo contrario devuelve 409. No se borran automáticamente referencias ni datos históricos de los otros microservicios.

```http
DELETE http://localhost:9094/api/usuarios/10001
```

#### 11. Crear evento

**Función:** Devuelve 201. El id es manual y positivo; si ya existe devuelve 409.

**Uso práctico:** espacioId debe existir en Soporte. activo false impide operaciones que requieren un evento activo. El evento simulado tiene nombre, espacioId y activo; no incluye cupoMaximo.

```http
POST http://localhost:9094/api/eventos
```

**Body → raw → JSON:**

```json
{
  "id": 10001,
  "nombre": "Evento de prueba Postman",
  "espacioId": 10001,
  "activo": true
}
```

#### 12. Listar eventos

**Función:** Devuelve 200. La búsqueda por ID devuelve 404 si no existe. Los listados de catálogo pueden incluir registros inactivos.

**Uso práctico:** espacioId debe existir en Soporte. activo false impide operaciones que requieren un evento activo. El evento simulado tiene nombre, espacioId y activo; no incluye cupoMaximo.

```http
GET http://localhost:9094/api/eventos
```

#### 13. Obtener evento

**Función:** Devuelve 200. La búsqueda por ID devuelve 404 si no existe. Los listados de catálogo pueden incluir registros inactivos.

**Uso práctico:** espacioId debe existir en Soporte. activo false impide operaciones que requieren un evento activo. El evento simulado tiene nombre, espacioId y activo; no incluye cupoMaximo.

```http
GET http://localhost:9094/api/eventos/10001
```

#### 14. Actualizar evento

**Función:** Devuelve 200. Envía el objeto completo; id del cuerpo y de la ruta deben coincidir. No es una actualización parcial.

**Uso práctico:** espacioId debe existir en Soporte. activo false impide operaciones que requieren un evento activo. El evento simulado tiene nombre, espacioId y activo; no incluye cupoMaximo.

```http
PUT http://localhost:9094/api/eventos/10001
```

**Body → raw → JSON:**

```json
{
  "id": 10001,
  "nombre": "Evento de prueba Postman",
  "espacioId": 10001,
  "activo": true
}
```

#### 15. Eliminar evento

**Función:** Devuelve 204. La eliminación de estos catálogos de Soporte es física.

**Uso práctico:** Para eliminar un espacio elimina o reasigna primero sus eventos; de lo contrario devuelve 409. No se borran automáticamente referencias ni datos históricos de los otros microservicios.

```http
DELETE http://localhost:9094/api/eventos/10001
```

#### 16. Registrar asistencia directamente

**Función:** Devuelve 201 si crea, o 200 si ya existe para ese estudiante/evento/día, con registradaAhora=false. Requiere que inscripción, evento y estudiante coincidan; inscripción INSCRITO no eliminada; estudiante activo ESTUDIANTE; evento activo y sesión reservada vigente hoy.

**Uso práctico:** MANUAL evita leer el QR, pero no evita validar fecha y horario. Admite metodoValidacion QR o MANUAL. En el flujo normal QR envía QR automáticamente. No envíes asistio ni fechaHoraEntrada: los asigna el servidor. Repetir fuera del horario puede ser rechazado porque la validación ocurre antes de devolver un registro existente.

```http
POST http://localhost:9094/api/asistencias
```

**Body → raw → JSON:**

```json
{
  "inscripcionId": 1,
  "eventoId": 10001,
  "estudianteId": 10001,
  "fechaEvento": "2026-10-20",
  "metodoValidacion": "MANUAL"
}
```

#### 17. Listar asistencias

**Función:** Devuelve 200 y un arreglo. Los filtros eventoId, estudianteId y fecha son opcionales y combinables. Sin filtros lista todos los registros.

**Uso práctico:** Úsalo para comprobar la entrada del alumno. No existen PUT, DELETE ni GET por id de asistencia en este controller.

```http
GET http://localhost:9094/api/asistencias?eventoId=10001&estudianteId=10001&fecha=2026-10-20
```

#### 18. Consultar cumplimiento por días

**Función:** Requiere eventoId y estudianteId. Devuelve 200 con días programados, días asistidos, fechas pendientes y cumpleTodasLasSesiones.

**Uso práctico:** Cuenta fechas distintas de sesiones reservadas vigentes. Una asistencia histórica de un día retirado del programa se conserva, pero no cuenta para el nuevo día. Si no hay sesiones requeridas, cumpleTodasLasSesiones=false. No emite constancias ni acredita automáticamente sus reglas institucionales.

```http
GET http://localhost:9094/api/asistencias/resumen?eventoId=10001&estudianteId=10001
```

## 3. Inscripciones

Relaciona un estudiante con una agenda de un evento. Se permiten varias agendas del mismo evento si sus sesiones no se empalman. La unicidad es por agenda y estudiante. Los estados admitidos son INSCRITO, CANCELADO y EN_LISTA_ESPERA. Una inscripción no sustituye una asistencia: el estudiante puede estar inscrito y no asistir.

### Catálogo rápido

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/inscripciones` | Crear inscripcion |
| GET | `/api/inscripciones` | Listar |
| GET | `/api/inscripciones/1` | Obtener |
| GET | `/api/inscripciones/buscar` | Buscar por evento y estudiante |
| PUT | `/api/inscripciones/1` | Actualizar |
| DELETE | `/api/inscripciones/1` | Eliminar logicamente |

### Uso de cada endpoint

#### 1. Inscribir un estudiante

**Función:** Devuelve 201 con id generado. Verifica evento activo, estudiante activo con rol ESTUDIANTE, espacio disponible y cupo si el estado es INSCRITO. Una inscripción existente no eliminada produce 409.

**Uso práctico:** Envía agendaId y estudianteId, sin id ni fechaInscripcion. La agenda debe estar reservada, publicada y con inscripciones abiertas. El evento se deriva de ella. El cupo total procede de cupoMaximo del evento; sin cupo, la solicitud ingresa a la lista de espera. POST restaura una pareja agenda–estudiante eliminada. Inscripciones migra automáticamente el índice de MySQL al arrancar; no requiere ejecutar SQL manual.

```http
POST http://localhost:9091/api/inscripciones
```

**Body → raw → JSON:**

```json
{
  "eventoId": 10001,
  "agendaId": 1,
  "estudianteId": 10001,
  "estado": "INSCRITO"
}
```

#### 2. Listar inscripciones

**Función:** Devuelve 200 y un arreglo de inscripciones no eliminadas.

**Uso práctico:** Filtra por eventoId, estudianteId, agendaId y estado. Una persona puede tener varias inscripciones del mismo evento; sólo INSCRITO permite registrar asistencia.

```http
GET http://localhost:9091/api/inscripciones
```

#### 3. Obtener una inscripción

**Función:** Devuelve 200 por id, o 404 si no existe o está eliminada.

**Uso práctico:** Para tu inscripción id=3 usa /api/inscripciones/3. Asistencia revisa explícitamente que no esté eliminada y que estado sea INSCRITO.

```http
GET http://localhost:9091/api/inscripciones/1
```

#### 4. Buscar inscripción por evento y estudiante

**Función:** Requiere eventoId y estudianteId positivos. Se puede indicar agendaId para elegir una agenda concreta. Devuelve 409 si hay varias coincidencias y no se indicó agendaId; 404 si no hay coincidencias. Puede devolver CANCELADO o EN_LISTA_ESPERA.

**Uso práctico:** QR indica agendaId y comprueba estado=INSCRITO. Para consultar todas las inscripciones del evento y alumno usa GET /api/inscripciones?eventoId=10001&estudianteId=10001.

```http
GET http://localhost:9091/api/inscripciones/buscar?eventoId=10001&estudianteId=10001&agendaId=1
```

#### 5. Cambiar estado de inscripción

**Función:** Devuelve 200. Mantén eventoId y estudianteId: son inmutables. Admite INSCRITO, CANCELADO y EN_LISTA_ESPERA. El regreso a INSCRITO vuelve a comprobar requisitos y cupo.

**Uso práctico:** Para cancelar usa el mismo cuerpo con estado CANCELADO. La cancelación libera cupo y no requiere consultar dependencias. No equivale a eliminación lógica.

```http
PUT http://localhost:9091/api/inscripciones/1
```

**Body → raw → JSON:**

```json
{
  "eventoId": 10001,
  "agendaId": 1,
  "estudianteId": 10001,
  "estado": "INSCRITO"
}
```

#### 6. Eliminar lógicamente una inscripción

**Función:** Devuelve 204 sin cuerpo. Marca eliminado=true y fechaEliminacion; deja de contar como inscripción válida para asistencia y cupo.

**Uso práctico:** Conserva la fila y las asistencias históricas. El listado y /buscar excluyen la inscripción eliminada.

```http
DELETE http://localhost:9091/api/inscripciones/1
```

## 4. Agenda

Cada registro define un rango base de días consecutivos y un horario diario. De él se crean sesiones que pueden reprogramarse o suspenderse individualmente. Estados: RESERVADO (ocupa y permite asistencia), BLOQUEADO (ocupa, no habilita asistencia) y CANCELADO (libera).

### Fechas y sesiones

| Campo | Significado |
|---|---|
| fechaInicio / fechaFin | Rango base inclusivo usado para crear las sesiones. |
| fechaInicioEfectiva / fechaFinEfectiva | Primera y última fecha de sesiones reservadas bajo una agenda reservada; pueden ser null si no hay ninguna. |
| sesiones[].fechaOriginal | Identidad original del día de sesión; se mantiene al moverlo. |
| sesiones[].fecha | Fecha actual en que se realizará esa sesión. |
| sesiones[].modificada | Indica que esa sesión recibió una modificación individual. |
| fechaEliminacion | Momento de la eliminación lógica; null mientras no se elimine. |

El rango efectivo es un resumen de extremos: no garantiza sesiones en todos los días intermedios. Para asistencia consulta las sesiones efectivas.

### Catálogo rápido

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/agenda` | Crear agenda |
| GET | `/api/agenda` | Listar agenda |
| GET | `/api/agenda/1` | Obtener agenda por ID |
| PUT | `/api/agenda/1` | Actualizar agenda |
| GET | `/api/agenda/disponibilidad` | Consultar disponibilidad |
| GET | `/api/agenda/sesiones` | Consultar sesiones efectivas |
| GET | `/api/agenda/1/sesiones` | Consultar sesiones administrativas |
| GET | `/api/agenda/qr/pendientes` | Consultar QR pendientes |
| PUT | `/api/agenda/1/sesiones/2026-10-21` | Reprogramar una sesion |
| DELETE | `/api/agenda/1/sesiones/2026-10-21` | Suspender una sesion |
| DELETE | `/api/agenda/1` | Eliminar agenda |

### Uso de cada endpoint

#### 1. Crear una programación

**Función:** Genera una sesión por cada día del rango, incluidos inicio y fin, con el mismo horario. Verifica evento activo, correspondencia evento–espacio, espacio disponible y ausencia de traslapes. Devuelve 201 con la agenda y sus sesiones. Solicita la generación de QR en segundo plano.

**Uso práctico:** Ejemplo: reservar el Aula 1 R1 los días 20 y 21 de octubre, de 09:00 a 11:00. No envíes id, sesiones, fechas efectivas ni campos de eliminación.

```http
POST http://localhost:9092/api/agenda
```

**Body → raw → JSON:**

```json
{
  "eventoId": 10001,
  "espacioId": 10001,
  "fechaInicio": "2026-10-20",
  "fechaFin": "2026-10-21",
  "horaInicio": "09:00:00",
  "horaFin": "11:00:00",
  "estadoDisponibilidad": "RESERVADO"
}
```

#### 2. Listar y filtrar agendas

**Función:** Devuelve 200 y un arreglo; sin coincidencias devuelve []. Los filtros eventoId, espacioId y fecha son opcionales y se combinan. Excluye agendas eliminadas.

**Uso práctico:** Quita todos los parámetros para listar todo. El filtro fecha busca la fecha actual de una sesión, incluso si fue reprogramada. Este listado administrativo puede incluir sesiones o agendas canceladas; no demuestra disponibilidad ni asistencia habilitada.

```http
GET http://localhost:9092/api/agenda?eventoId=10001&espacioId=10001&fecha=2026-10-20
```

#### 3. Obtener una agenda

**Función:** Devuelve 200 con una agenda, sus fechas base, fechas efectivas y sesiones. Si no existe o fue eliminada: 404.

**Uso práctico:** Usa el id real de la agenda, no eventoId. En tus datos, la agenda 2 corresponde al evento 10001.

```http
GET http://localhost:9092/api/agenda/1
```

#### 4. Actualizar la programación completa

**Función:** Devuelve 200. Permite cambiar rango, horario, referencias y estado respetando validaciones y ocupación. Las excepciones modificadas se conservan si su fechaOriginal sigue dentro del rango base.

**Uso práctico:** Para cancelar toda la agenda envía los mismos evento, espacio, rango y horario base, con estadoDisponibilidad CANCELADO. Para mover solo un día usa el endpoint de sesión.

```http
PUT http://localhost:9092/api/agenda/1
```

**Body → raw → JSON:**

```json
{
  "eventoId": 10001,
  "espacioId": 10001,
  "fechaInicio": "2026-10-20",
  "fechaFin": "2026-10-21",
  "horaInicio": "09:00:00",
  "horaFin": "11:00:00",
  "estadoDisponibilidad": "RESERVADO"
}
```

#### 5. Consultar un horario libre

**Función:** Requiere espacioId, fecha, horaInicio y horaFin. Devuelve 200 con disponible true/false; consulta disponibilidad del espacio y traslapes, sin crear reserva.

**Uso práctico:** Si disponible=false no debes asumir un error HTTP. RESERVADO y BLOQUEADO ocupan; CANCELADO libera. Se permiten horarios contiguos: 09:00–11:00 y 11:00–12:00.

```http
GET http://localhost:9092/api/agenda/disponibilidad?espacioId=10001&fecha=2026-10-22&horaInicio=10:00:00&horaFin=11:00:00
```

Respuesta ilustrativa si está libre:

```json
{
  "espacioId": 10001,
  "fecha": "2026-10-22",
  "horaInicio": "10:00:00",
  "horaFin": "11:00:00",
  "disponible": true
}
```

#### 6. Consultar sesiones efectivas de un evento

**Función:** Requiere eventoId; fecha es opcional. Devuelve solo sesiones RESERVADO vigentes bajo una agenda RESERVADO no eliminada. Devuelve 200 y arreglo, o [] si no hay.

**Uso práctico:** Es el endpoint que utilizan QR y Asistencia para decidir qué días y horarios cuentan. Usa eventoId=10001&fecha=2026-10-20 para inspeccionar un día.

```http
GET http://localhost:9092/api/agenda/sesiones?eventoId=10001&fecha=2026-10-20
```

#### 7. Consultar sesiones administrativas

**Función:** Devuelve 200 con las sesiones no eliminadas de la agenda, incluidas las canceladas. Expone fechaOriginal, fecha, horas, estado y modificada.

**Uso práctico:** Sirve para identificar cuál fecha original usar en la ruta de reprogramación y revisar suspensiones.

```http
GET http://localhost:9092/api/agenda/1/sesiones
```

#### 8. Consultar generación QR pendiente

**Función:** Devuelve hasta 10 solicitudes no completadas, ordenadas por id. Permite revisar reintentos cuando QR no está disponible. 200; [] significa que no hay solicitudes pendientes en esa consulta.

**Uso práctico:** No es un listado de imágenes ni dispara una generación manual. El publicador procesa las solicitudes en segundo plano; tras recuperar QR puede reintentarlas.

```http
GET http://localhost:9092/api/agenda/qr/pendientes
```

#### 9. Reprogramar o modificar una sesión

**Función:** Devuelve 200 con la sesión modificada. La ruta usa fechaOriginal; el body contiene la nueva fecha y horario. Valida ocupación del destino. Una agenda global CANCELADO debe reactivarse primero.

**Uso práctico:** Mover el día 21 al 22 mantiene fechaOriginal=2026-10-21 y cambia fecha=2026-10-22, modificada=true. La nueva fecha puede quedar fuera del rango base. Puede usarse RESERVADO para reactivar una sesión cancelada si la agenda lo permite.

```http
PUT http://localhost:9092/api/agenda/1/sesiones/2026-10-21
```

**Body → raw → JSON:**

```json
{
  "fecha": "2026-10-22",
  "horaInicio": "10:00:00",
  "horaFin": "11:00:00",
  "estadoDisponibilidad": "RESERVADO"
}
```

#### 10. Suspender una sola sesión

**Función:** Devuelve 204 sin cuerpo. Marca esa sesión CANCELADO y modificada=true; no borra toda la agenda. La ruta sigue usando fechaOriginal aunque ya se haya movido.

**Uso práctico:** Si moviste el 21 al 22, esta ruta suspende la sesión trasladada al 22. Para cambiar su fecha otra vez usa PUT con la misma ruta original.

```http
DELETE http://localhost:9092/api/agenda/1/sesiones/2026-10-21
```

#### 11. Eliminar lógicamente la agenda

**Función:** Devuelve 204 sin cuerpo. Marca la agenda eliminada, registra fechaEliminacion y deja de ofrecer sus sesiones como vigentes.

**Uso práctico:** No elimina inscripciones ni asistencias de otros servicios. Los QR históricos pueden seguir consultables, pero ya no validan acceso sin sesión vigente.

```http
DELETE http://localhost:9092/api/agenda/1
```

## 5. QR

El modelo actual es un QR por evento y fecha de sesión, compartido por los estudiantes inscritos. Ya no es un QR por inscripción ni se invalida globalmente con el primer escaneo. El token se representa como imagen; la base guarda su hash.

### Catálogo rápido

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/qr/eventos/10001/generar` | Generar QR faltantes del evento |
| GET | `/api/qr` | Listar |
| GET | `/api/qr/eventos/10001` | Listar QR del evento y seleccionar hoy |
| GET | `/api/qr/1` | Obtener QR |
| PUT | `/api/qr/1` | Regenerar y guardar token |
| GET | `/api/qr/1/imagen` | Ver imagen PNG |
| POST | `/api/qr/validar` | Validar y registrar asistencia |
| POST | `/api/qr` | Crear QR de un dia |
| DELETE | `/api/qr/1` | Eliminar logicamente QR |

### Uso de cada endpoint

#### 1. Generar QR diarios faltantes

**Función:** Devuelve 200 con los QR visibles para las fechas de sesiones reservadas. Una fecha corresponde a un QR compartido por los estudiantes. Reintentar no duplica ni rota los QR existentes.

**Uso práctico:** Agenda ya solicita esta generación automáticamente. Si no hay sesiones reservadas puede devolver []. Un QR revocado no se restaura automáticamente con esta operación.

```http
POST http://localhost:9093/api/qr/eventos/10001/generar
```

#### 2. Listar QR visibles

**Función:** Devuelve 200 con registros no eliminados. Puede incluir QR de días pasados o de sesiones posteriormente suspendidas.

**Uso práctico:** Que un QR aparezca aquí no significa que siga siendo válido para registrar asistencia.

```http
GET http://localhost:9093/api/qr
```

#### 3. Listar QR por evento

**Función:** Devuelve 200 con registros visibles de ese evento. Puede devolver [] sin que eso demuestre si el evento existe en el catálogo.

**Uso práctico:** Elige el registro cuya fechaEvento coincida con el día que necesitas; no asumas que el primer QR es el de hoy.

```http
GET http://localhost:9093/api/qr/eventos/10001
```

#### 4. Obtener un QR

**Función:** Devuelve 200 con metadatos e imagen Base64, o 404 si no existe o fue eliminado.

**Uso práctico:** El id de la ruta es el ID del QR, no el evento ni la inscripción. El código hash no es el token para validar.

```http
GET http://localhost:9093/api/qr/1
```

#### 5. Regenerar un QR y obtener token

**Función:** Devuelve 200 con codigoQr y token nuevo. Evento y fecha son inmutables: el body debe coincidir con el registro. Valida evento activo y sesión reservada. También puede restaurar un QR revocado.

**Uso práctico:** El token anterior deja de funcionar y las asistencias existentes se conservan. Para un día reprogramado diferente genera el QR de ese nuevo día.

```http
PUT http://localhost:9093/api/qr/1
```

**Body → raw → JSON:**

```json
{
  "eventoId": 10001,
  "fechaEvento": "2026-10-20"
}
```

#### 6. Obtener imagen PNG

**Función:** Devuelve 200 con bytes image/png; no JSON. QR inexistente o sin imagen: 404.

**Uso práctico:** En Postman usa Preview o guarda la respuesta. La imagen contiene un token de texto; escanearla no registra asistencia por sí solo.

```http
GET http://localhost:9093/api/qr/1/imagen
```

#### 7. Validar QR y registrar asistencia

**Función:** Devuelve 200 con el resultado de asistencia. Verifica token, expiración, día, sesión y horario, evento activo, estudiante activo e inscripción INSCRITO. Llama a Asistencia.

**Uso práctico:** El mismo QR sirve para varios estudiantes inscritos. Repetir para el mismo estudiante y día dentro de una sesión vigente devuelve la asistencia existente con registradaAhora=false; no es un QR de uso único global.

```http
POST http://localhost:9093/api/qr/validar
```

**Body → raw → JSON:**

```json
{
  "token": "PEGA_AQUI_EL_TOKEN_REAL",
  "estudianteId": 10001
}
```

#### 8. Crear manualmente un QR diario

**Función:** Devuelve 201 con codigoQr y token. Requiere evento activo y sesión reservada en fechaEvento. Si ya existe ese evento/día: 409, incluso si fue revocado.

**Uso práctico:** Es una alternativa a la generación automática. Si Agenda lo creó, usa listar y PUT para obtener un nuevo token. No envíes hash, imagen ni fechas de generación.

```http
POST http://localhost:9093/api/qr
```

**Body → raw → JSON:**

```json
{
  "eventoId": 10001,
  "fechaEvento": "2026-10-20"
}
```

#### 9. Revocar un QR

**Función:** Devuelve 204 sin cuerpo. El registro se elimina lógicamente y su token deja de validarse.

**Uso práctico:** No borra asistencias. No es necesario eliminar un QR por haber sido escaneado ni por haber expirado.

```http
DELETE http://localhost:9093/api/qr/1
```

## 6. Eureka

No contiene controllers de negocio propios en este proyecto. Las siguientes rutas pertenecen al servidor Eureka y sirven para diagnóstico.

### Catálogo rápido

| Método | Ruta | Uso |
|---|---|---|
| GET | `/eureka/apps` | Ver registro de aplicaciones |
| GET | `/` | Abrir dashboard |

### Uso de cada endpoint

#### 1. Consultar registro Eureka

**Función:** Consulta las aplicaciones registradas; usa Accept: application/json para solicitar JSON.

**Uso práctico:** Que una aplicación figure registrada no garantiza que todas sus dependencias o bases de datos funcionen. Si el registro está vacío o no disponible, revisa el arranque y configuración.

```http
GET http://localhost:9099/eureka/apps
```

#### 2. Ver panel Eureka

**Función:** Devuelve el panel HTML del servidor; 200 si está accesible.

**Uso práctico:** Abre la URL en un navegador. Revisa las instancias registradas.

```http
GET http://localhost:9099/
```

## 7. Caso práctico completo

### Escenario y preparación

El evento **Taller de programación** se realizará en **Aula 1 R1**, los días **20 y 21 de octubre de 2026**, de **09:00 a 11:00**. El estudiante **Ana Pérez** debe inscribirse y registrar asistencia en cada día.

Supón que Soporte usa ID 10001 para el espacio, el evento y el estudiante. Si ya existen en tu base, no vuelvas a crearlos: consúltalos y verifica sus atributos. Si usas otros IDs, cambia todas las referencias relacionadas.

### Paso 1. Crear los datos de soporte

```http
POST http://localhost:9094/api/espacios
```

```json
{"id":10001,"nombre":"Aula 1 R1","capacidad":30,"estado":"DISPONIBLE","estatus":1}
```

```http
POST http://localhost:9094/api/usuarios
```

```json
{"id":10001,"nombre":"Ana Pérez","rol":"ESTUDIANTE","activo":true}
```

```http
POST http://localhost:9094/api/eventos
```

```json
{"id":10001,"nombre":"Taller de programación","espacioId":10001,"activo":true}
```

Espera 201 en las tres creaciones. Cada respuesta contiene los datos de ese catálogo.

### Paso 2. Comprobar disponibilidad y programar

```http
GET http://localhost:9092/api/agenda/disponibilidad?espacioId=10001&fecha=2026-10-20&horaInicio=09:00:00&horaFin=11:00:00
```

Consulta también el día 21. La consulta no reserva: al crear se vuelve a verificar ocupación.

```http
POST http://localhost:9092/api/agenda
```

```json
{
  "eventoId": 10001,
  "espacioId": 10001,
  "fechaInicio": "2026-10-20",
  "fechaFin": "2026-10-21",
  "horaInicio": "09:00:00",
  "horaFin": "11:00:00",
  "estadoDisponibilidad": "RESERVADO"
}
```

Espera 201. Supongamos que recibes **id=2**; usa el ID real de tu respuesta. Se crean dos sesiones. Inicialmente fechaInicioEfectiva=2026-10-20 y fechaFinEfectiva=2026-10-21.

```http
GET http://localhost:9092/api/agenda/2/sesiones
```

### Paso 3. Inscribir a Ana

```http
POST http://localhost:9091/api/inscripciones
```

```json
{"eventoId":10001,"estudianteId":10001,"estado":"INSCRITO"}
```

Espera 201. Supongamos que devuelve **id=3**. No envíes ese id en el POST; se obtiene de la respuesta.

También puedes recuperar su inscripción mediante:

```http
GET http://localhost:9091/api/inscripciones/buscar?eventoId=10001&estudianteId=10001&agendaId=1
```

### Paso 4. Obtener el QR del día

Agenda solicita los QR automáticamente. Para completar faltantes o reintentar explícitamente:

```http
POST http://localhost:9093/api/qr/eventos/10001/generar
GET http://localhost:9093/api/qr/eventos/10001
```

Son dos peticiones distintas. Busca el registro con fechaEvento=2026-10-20. Supongamos que su id es **7**.

La generación por evento devuelve registros e imágenes, pero no el token en texto. Para probar en Postman obtén uno nuevo:

```http
PUT http://localhost:9093/api/qr/7
```

```json
{"eventoId":10001,"fechaEvento":"2026-10-20"}
```

La respuesta tiene esta estructura; el texto de token mostrado es solo descriptivo:

```json
{
  "codigoQr": {
    "id": 7,
    "eventoId": 10001,
    "fechaEvento": "2026-10-20",
    "codigoHash": "HASH_GENERADO_POR_EL_SERVIDOR",
    "qrImagenBase64Url": "data:image/png;base64,IMAGEN_GENERADA",
    "fechaGeneracion": "2026-10-20T09:20:00",
    "fechaExpiracion": "2026-10-21T00:00:00",
    "eliminado": false,
    "fechaEliminacion": null
  },
  "token": "COPIA_EL_TOKEN_REAL_DE_TU_RESPUESTA"
}
```

Para ver la imagen:

```http
GET http://localhost:9093/api/qr/7/imagen
```

Regenerar cambia el token y la imagen: si ya distribuiste el QR anterior tendrás que utilizar el nuevo.

### Paso 5. Registrar asistencia por QR

Ejecuta durante la sesión del **20 de octubre entre 09:00 y antes de 11:00**, usando el token real:

```http
POST http://localhost:9093/api/qr/validar
```

```json
{
  "token": "COPIA_EL_TOKEN_REAL_DE_TU_RESPUESTA",
  "estudianteId": 10001
}
```

Respuesta ilustrativa 200:

```json
{
  "asistenciaId": 1,
  "inscripcionId": 3,
  "eventoId": 10001,
  "estudianteId": 10001,
  "fechaEvento": "2026-10-20",
  "fechaHoraEntrada": "2026-10-20T09:30:00",
  "asistio": true,
  "registradaAhora": true
}
```

Si repites dentro del horario, devuelve la misma asistencia con registradaAhora=false. Otro estudiante inscrito puede usar el mismo QR y tendrá su propia asistencia.

El teléfono solo lee el token. Para que un escaneo registre asistencia, una aplicación lectora debe enviarlo junto a la identidad del estudiante a este endpoint. Actualmente Postman puede simular ese envío.

### Paso 6. Alternativa: registrar asistencia manual

Si Ana no puede escanear, durante la misma sesión puedes registrar:

```http
POST http://localhost:9094/api/asistencias
```

```json
{
  "inscripcionId": 3,
  "eventoId": 10001,
  "estudianteId": 10001,
  "fechaEvento": "2026-10-20",
  "metodoValidacion": "MANUAL"
}
```

Si es nueva: 201. Si ya se registró por QR: 200 con registradaAhora=false; no crea una segunda asistencia ni cambia el método original. La respuesta directa usa **id**, mientras la respuesta de QR usa **asistenciaId**.

**No envíes fechaEvento=2026-10-21 cuando hoy sea 2026-10-20.** Tampoco registres a las 17:00 si el horario vigente es 09:00–11:00. Ambas situaciones producen 409 “Fecha o horario sin sesion reservada”. MANUAL no permite asistencia retroactiva ni anticipada.

### Paso 7. Revisar pendientes

```http
GET http://localhost:9094/api/asistencias/resumen?eventoId=10001&estudianteId=10001
```

Después de asistir solo al primer día, la respuesta ilustrativa es:

```json
{
  "eventoId": 10001,
  "estudianteId": 10001,
  "diasProgramados": 2,
  "diasAsistidos": 1,
  "fechasPendientes": ["2026-10-21"],
  "cumpleTodasLasSesiones": false
}
```

El día 21 debe usarse el QR de ese día o el registro manual durante su horario. Al completar ambos días, el resumen tendrá diasAsistidos=2, fechasPendientes=[] y cumpleTodasLasSesiones=true. Este resultado no emite una constancia por sí solo.

### Paso 8. Reprogramar el segundo día

Antes de la segunda sesión se decide moverla del **21 al 22**, de **10:00 a 11:00**:

```http
PUT http://localhost:9092/api/agenda/2/sesiones/2026-10-21
```

```json
{
  "fecha": "2026-10-22",
  "horaInicio": "10:00:00",
  "horaFin": "11:00:00",
  "estadoDisponibilidad": "RESERVADO"
}
```

Resultado: fechaOriginal=2026-10-21, fecha=2026-10-22 y modificada=true. El rango base continúa siendo 20–21, pero los extremos efectivos serán 20–22; **no habrá una sesión vigente el 21 por esa reserva**.

El QR del 21 puede conservarse como registro histórico, pero no habilita asistencia sin sesión vigente. Agenda solicita la generación del QR del 22. Consulta los QR y utiliza el nuevo registro en esa fecha.

Si necesitas volver a mover esa misma sesión, la ruta sigue terminando en **2026-10-21**, no en 2026-10-22.

### Paso 9. Suspender o cancelar

Para suspender únicamente esa sesión:

```http
DELETE http://localhost:9092/api/agenda/2/sesiones/2026-10-21
```

Devuelve 204 y deja la sesión CANCELADO. Si ya había sido movida al 22, suspende esa sesión trasladada. Para restaurarla utiliza PUT con los datos deseados y estado RESERVADO.

Para cancelar toda la agenda conserva el rango y horario base y cambia solo el estado:

```http
PUT http://localhost:9092/api/agenda/2
```

```json
{
  "eventoId": 10001,
  "espacioId": 10001,
  "fechaInicio": "2026-10-20",
  "fechaFin": "2026-10-21",
  "horaInicio": "09:00:00",
  "horaFin": "11:00:00",
  "estadoDisponibilidad": "CANCELADO"
}
```

Para cancelar la inscripción de Ana, que es una acción distinta:

```http
PUT http://localhost:9091/api/inscripciones/3
```

```json
{"eventoId":10001,"estudianteId":10001,"estado":"CANCELADO"}
```

Las asistencias históricas se conservan. El resumen se calcula con las fechas reservadas del programa actual: suspender o retirar un día puede cambiar qué fechas se consideran pendientes.

## 8. Errores y diagnóstico

Los códigos dependen de la operación. Un mismo dato ausente puede producir 404 al consultar directamente un catálogo y 422 cuando otro servicio lo necesita como referencia.

| Código | Causa habitual | Qué revisar |
|---|---|---|
| 400 | JSON inválido, campo obligatorio faltante, ID no positivo, rango u horario inválido, identidad inmutable cambiada. | Método, URL, Body, nombres exactos de campos y tipos. |
| 404 | Recurso local inexistente, QR revocado/token antiguo o sesión original ausente. | Usa el ID correcto del recurso y, al mover sesiones, su fechaOriginal. |
| 409 | Duplicado, sin cupo, traslape, evento inactivo, espacio no disponible, fecha/horario de asistencia inválidos o inscripción no confirmada. | Estado actual y reglas específicas del endpoint. |
| 410 | QR de un día expirado. | Usa el QR de hoy y una sesión vigente. |
| 422 | Referencia remota inexistente o estudiante/inscripción incompatibles. | Evento, estudiante, rol, actividad y correspondencia entre IDs. |
| 502 | Respuesta de una dependencia incompatible o error remoto no clasificado como indisponibilidad. | Contratos, endpoints y configuración de los servicios. |
| 503 | Dependencia necesaria sin conexión o sin respuesta. | Inicia el servicio indicado y revisa sus puertos y base de datos. |

Ejemplo del error de asistencia:

```json
{
  "timestamp": "2026-10-20T23:06:27.326294600Z",
  "status": 409,
  "mensaje": "Fecha o horario sin sesion reservada",
  "ruta": "/api/asistencias",
  "errores": {}
}
```

La Z del timestamp indica UTC. No uses esa hora como si fuera automáticamente la hora local de la sesión; las validaciones de QR y Asistencia usan el reloj configurado del servicio.

### Diagnóstico del 409 de asistencia

1. Consulta la inscripción por ID: deben coincidir evento y estudiante, eliminado=false y estado=INSCRITO.
2. Consulta `GET http://localhost:9092/api/agenda/sesiones?eventoId=10001`.
3. Busca una sesión RESERVADO cuya fecha sea hoy.
4. Revisa que la hora local actual esté entre horaInicio incluida y horaFin excluida.
5. Usa esa misma fecha en el body manual. No basta con cambiar la fecha si ya terminó el horario.
6. Si la sesión se suspendió o reprogramó, utiliza su fecha actual y su horario vigente.

### Comprobar indisponibilidad sin confundirla con listados

Una consulta local de listado puede funcionar aunque una dependencia esté caída, porque no siempre realiza llamadas remotas. Para probar 503 utiliza una operación que sí requiera esa dependencia; por ejemplo, crear una inscripción nueva necesita consultar los catálogos. No esperes que todas las rutas fallen al detener un servicio.

## 9. Reglas y límites actuales

- El control de cupos de Inscripciones usa la capacidad del espacio del evento, no cupoMaximo ni asistencia acumulada.
- Una lista de espera no equivale a inscripción confirmada y no habilita asistencia. El cambio de estado se realiza mediante PUT; no hay un endpoint de promoción automática.
- Los cambios de Agenda no cancelan automáticamente las inscripciones. QR y Asistencia consultan las sesiones para aplicar la programación vigente.
- Una asistencia es por estudiante, evento y fecha; no registra por separado cada franja horaria del mismo día. El resumen cuenta días distintos.
- La eliminación lógica conserva filas. Agenda y QR excluyen eliminados de sus consultas normales. En Inscripciones, el listado y la consulta por ID actuales pueden incluirlos; /buscar los excluye.
- Soporte elimina físicamente los catálogos. No existe una transacción ni borrado en cascada entre bases de microservicios.
- Los QR expirados o suspendidos pueden conservar imagen y metadatos. Consultar o ver la imagen no demuestra que puedan validar asistencia.
- La API actual recibe estudianteId en el body. El flujo descrito no acredita una integración de autenticación/JWT que derive automáticamente la identidad del usuario.
- Asistencia de Soporte no implementa edición, eliminación ni captura retroactiva. No existe todavía emisión de constancias en estos controllers.
- Los ejemplos son solicitudes para pruebas locales; antes de repetir creaciones elige IDs libres y revisa reservas existentes.

