import http, { cancelarSolicitudes } from './HttpClient'
let estado = { fase: 'cargando', identidad: null, error: '' }
let restauracion = null
const listeners = new Set()
// Retirar claves heredadas sin leer ni reutilizar sus JWT.
try {
  for (const key of ['eventoitch_token', 'eventoitch_expiracion', 'eventoitch-token', 'accessToken']) {
    window.localStorage.removeItem(key); window.sessionStorage.removeItem(key)
  }
} catch { /* La sesión por cookie funciona aunque el almacenamiento web esté bloqueado. */ }
function publicar(fase, identidad = null, error = '') {
  estado = { fase, identidad, error }; listeners.forEach(listener => listener())
}
export const obtenerSesion = () => estado
export const suscribirSesion = listener => { listeners.add(listener); return () => listeners.delete(listener) }
export const obtenerIdentidad = () => estado.identidad || {}
export const obtenerExpiracion = () => Date.parse(estado.identidad?.expiraEn || '') || 0
export const haySesion = () => estado.fase === 'activa' && obtenerExpiracion() > Date.now()
export const tieneRol = (...roles) => roles.some(rol => obtenerIdentidad().roles?.includes(rol))
export function guardarSesion(data) {
  if (!data?.usuarioId || !Array.isArray(data.roles) || !Date.parse(data.expiraEn) || 'token' in data) throw new Error('No se pudo confirmar la identidad de la cuenta.')
  const rolesActuales = [...(estado.identidad?.roles || [])].sort().join('|')
  const rolesNuevos = [...data.roles].sort().join('|')
  if (estado.identidad?.usuarioId !== data.usuarioId || estado.identidad?.expiraEn !== data.expiraEn ||
      estado.identidad?.aprobada !== data.aprobada || rolesActuales !== rolesNuevos) cancelarSolicitudes()
  publicar('activa', data)
}
export function invalidarSesion() { restauracion = null; cancelarSolicitudes(); publicar('anonima') }
export function restaurarSesion() {
  if (restauracion) return restauracion
  const pendiente = http.get('/sesion/me', { _silenciar401: true }).then(({ data }) => guardarSesion(data))
    .catch(error => {
      if (error.code === 'ERR_CANCELED') return
      if (error.response?.status === 401) invalidarSesion()
      else publicar('error', null, obtenerMensajeError(error, 'No se pudo comprobar tu sesión.'))
    }).finally(() => { if (restauracion === pendiente) restauracion = null })
  restauracion = pendiente; return pendiente
}
export async function cerrarSesion() {
  const { data } = await http.post('/sesion/logout', null)
  invalidarSesion()
  return data.revocada ? '' : 'Se cerró el acceso en este navegador, pero no se pudo confirmar la revocación en el servidor.'
}
window.addEventListener('eventoitch:sesion-invalida', () => { restauracion = null; publicar('anonima') })
export function obtenerMensajeError(error, mensajePredeterminado = 'No se pudo completar la operación.') {
  const status = error.response?.status
  if (error.code === 'ERR_CANCELED') return ''
  if (status === 401) return 'La sesión venció o las credenciales no son válidas. Inicia sesión de nuevo.'
  if (error.response?.data?.codigo === 'CSRF_INVALIDO') return 'La verificación de seguridad venció. Vuelve a intentar la operación.'
  if (status === 403) return 'No se autorizó la operación. Comprueba tus permisos y vuelve a intentarlo para renovar la verificación de seguridad.'
  if (status === 409) return mensajePublico(error.response?.data?.detail || error.response?.data?.message, 'Los datos cambiaron o existe un conflicto. Revisa la información antes de continuar.')
  if ([502, 503, 504].includes(status)) return 'Un servicio no está disponible. Si estabas guardando, comprueba el resultado antes de repetir.'
  if (error.code === 'ECONNABORTED') return 'Se agotó el tiempo de espera. Comprueba el resultado antes de repetir una operación.'
  if (status >= 500) return 'No pudimos completar la operación en este momento. Intenta de nuevo más tarde.'
  return mensajePublico(error.response?.data?.message || error.response?.data?.detail || error.response?.data?.error ||
    (typeof error.response?.data === 'string' ? error.response.data : '') ||
    (error.request ? 'No fue posible conectar con EventoITCH.' : error.message), mensajePredeterminado)
}
function mensajePublico(mensaje, alternativo) {
  if (typeof mensaje !== 'string' || !mensaje.trim() || mensaje.length > 500 || /exception|stacktrace|sql|hibernate|jdbc|feign|jwt|<html|json parse|failed to fetch|network error|cannot read|undefined|is not a function/i.test(mensaje)) return alternativo
  if (/inscripci[oó]n.*(?:utilice PUT|use PUT|actualice o restaure)/i.test(mensaje)) return 'Ya tienes una inscripción para ese horario. Consulta Mis inscripciones o comunícate con la organización.'
  const campos = { fechaInicio: 'fecha de inicio', fechaFin: 'fecha de cierre', horaInicio: 'hora de inicio', horaFin: 'hora de cierre', inscripcionInicio: 'apertura de inscripciones', inscripcionFin: 'cierre de inscripciones', eventoId: 'evento', agendaId: 'horario', estudianteId: 'estudiante', espacioId: 'espacio' }
  return mensaje.replace(/\b(?:fechaInicio|fechaFin|horaInicio|horaFin|inscripcionInicio|inscripcionFin|eventoId|agendaId|estudianteId|espacioId)\b/g, campo => campos[campo])
}
