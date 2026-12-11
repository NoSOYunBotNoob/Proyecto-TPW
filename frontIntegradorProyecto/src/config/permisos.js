export const ROLES = Object.freeze({
  ADMINISTRADOR: 'ROLE_ADMINISTRADOR', USUARIO: 'ROLE_USUARIO', ORGANIZADOR: 'ROLE_ORGANIZADOR',
  ESTUDIANTE: 'ROLE_ESTUDIANTE', DOCENTE: 'ROLE_DOCENTE', GENERAL_INVITADO: 'ROLE_GENERAL_INVITADO',
})
const lectores = [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR, ROLES.DOCENTE, ROLES.ESTUDIANTE, ROLES.GENERAL_INVITADO]
export function esEstudianteParticipante(identidad) {
  const roles = identidad?.roles || []
  return roles.includes(ROLES.ESTUDIANTE) && !roles.includes(ROLES.ORGANIZADOR) && !roles.includes(ROLES.ADMINISTRADOR)
}
export function esSolicitanteParticipacion(identidad) {
  const roles = identidad?.roles || []
  return identidad?.aprobada === true
    && (roles.includes(ROLES.DOCENTE) || roles.includes(ROLES.GENERAL_INVITADO))
    && !roles.includes(ROLES.ORGANIZADOR)
    && !roles.includes(ROLES.ADMINISTRADOR)
}
const capacidades = {
  verEventos: lectores, verCategorias: lectores, verEspacios: lectores, verTipos: lectores,
  verAgenda: lectores, verInscripciones: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR, ROLES.ESTUDIANTE, ROLES.DOCENTE, ROLES.GENERAL_INVITADO],
  verQr: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR, ROLES.ESTUDIANTE, ROLES.DOCENTE, ROLES.GENERAL_INVITADO],
  verAsistencia: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR, ROLES.DOCENTE, ROLES.ESTUDIANTE, ROLES.GENERAL_INVITADO],
  verConstancias: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR, ROLES.DOCENTE, ROLES.ESTUDIANTE, ROLES.GENERAL_INVITADO],
  verNotificaciones: lectores, verClima: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR],
  gestionarCategorias: [ROLES.ADMINISTRADOR],
  perfil: Object.values(ROLES), usuarios: [ROLES.ADMINISTRADOR], accesos: [ROLES.ADMINISTRADOR],
  reportes: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR, ROLES.DOCENTE, ROLES.ESTUDIANTE, ROLES.GENERAL_INVITADO],
  gestionarEventos: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR],
  gestionarEspacios: [ROLES.ADMINISTRADOR, ROLES.ORGANIZADOR], gestionarTiposEspacio: [ROLES.ADMINISTRADOR],
  inscripcionPropia: [ROLES.ESTUDIANTE],
  solicitudParticipacion: [ROLES.DOCENTE, ROLES.GENERAL_INVITADO],
}
// Presentación: un rol no demuestra responsabilidad o propiedad de un evento.
export function puede(identidad, capacidad, { propietarioId, organizadorId } = {}) {
  if (!identidad || !capacidades[capacidad]) return false
  const roles = identidad.roles || []
  if (capacidad !== 'perfil' && identidad.aprobada !== true) return false
  if (!capacidades[capacidad].some(rol => roles.includes(rol))) return false
  if (capacidad === 'inscripcionPropia' && roles.includes(ROLES.ADMINISTRADOR)) return false
  if (capacidad === 'solicitudParticipacion' && (roles.includes(ROLES.ADMINISTRADOR) || roles.includes(ROLES.ORGANIZADOR))) return false
  if (roles.includes(ROLES.ADMINISTRADOR)) return true
  return [propietarioId, organizadorId].every(id => id == null || String(id) === String(identidad.usuarioId))
}
export function puedeParticipar(identidad) {
  return puede(identidad, 'inscripcionPropia') || puede(identidad, 'solicitudParticipacion')
}
export const navegacion = [
  { ruta: '/eventos', texto: 'Calendario de eventos', icono: 'calendar3', capacidad: 'verEventos' },
  { ruta: '/inscripciones', texto: 'Inscripciones', icono: 'person-check', capacidad: 'verInscripciones' },
  { ruta: '/qr', texto: 'Códigos QR', icono: 'qr-code', capacidad: 'verQr' },
  { ruta: '/asistencia', texto: 'Asistencia', icono: 'check2-square', capacidad: 'verAsistencia' },
  { ruta: '/constancias', texto: 'Constancias', icono: 'file-earmark-check', capacidad: 'verConstancias' },
  { ruta: '/notificaciones', texto: 'Notificaciones', icono: 'bell', capacidad: 'verNotificaciones' },
  { ruta: '/categorias', texto: 'Categorías', icono: 'tags', capacidad: 'verCategorias' },
  { ruta: '/espacios', texto: 'Espacios', icono: 'geo-alt', capacidad: 'verEspacios' },
  { ruta: '/tipos-espacio', texto: 'Tipos de espacio', icono: 'buildings', capacidad: 'verTipos' },
  { ruta: '/perfil', texto: 'Mi perfil', icono: 'person-circle', capacidad: 'perfil' },
  { ruta: '/usuarios', texto: 'Usuarios y accesos', icono: 'people', capacidad: 'usuarios' },
  { ruta: '/reportes', texto: 'Reportes', icono: 'file-earmark-bar-graph', capacidad: 'reportes' },
]
export const gruposNavegacion = [
  { id: 'actividades', texto: 'Calendario y clima', icono: 'calendar3', rutas: ['/eventos'] },
  { id: 'participacion', texto: 'Participación', icono: 'person-check', rutas: ['/inscripciones', '/qr', '/asistencia', '/constancias'] },
  { id: 'gestion', texto: 'Gestión y recursos', icono: 'grid', rutas: ['/usuarios', '/categorias', '/espacios', '/tipos-espacio', '/reportes'] },
  { id: 'cuenta', texto: 'Mi cuenta', icono: 'person-circle', rutas: ['/notificaciones', '/perfil'] },
]
