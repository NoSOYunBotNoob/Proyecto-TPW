import axios from 'axios'
let csrf = null, solicitudCsrf = null, versionSesion = 0
let cancelacion = new AbortController()
const http = axios.create({ baseURL: '/backend', withCredentials: true, timeout: 35000, xsrfCookieName: null })
export const obtenerVersionSesion = () => versionSesion
export function cancelarSolicitudes() {
  versionSesion += 1; cancelacion.abort(); cancelacion = new AbortController()
  csrf = null; solicitudCsrf = null
  window.dispatchEvent(new Event('eventoitch:limpiar-datos'))
}
async function obtenerCsrf() {
  if (csrf) return csrf
  if (!solicitudCsrf) {
    const version = versionSesion
    const pendiente = axios.get('/backend/sesion/csrf', { withCredentials: true, timeout: 35000, signal: cancelacion.signal })
      .then(({ data }) => {
        if (version !== versionSesion) throw new axios.CanceledError()
        if (data.headerName !== 'X-XSRF-TOKEN' || !data.csrfToken) throw new Error('No fue posible preparar la verificación de seguridad.')
        csrf = data; return data
      }).finally(() => { if (solicitudCsrf === pendiente) solicitudCsrf = null })
    solicitudCsrf = pendiente
  }
  return solicitudCsrf
}
http.interceptors.request.use(async config => {
  if (!config.url?.startsWith('/') || config.url.startsWith('//') || config.baseURL !== '/backend') throw new Error('La solicitud debe utilizar la entrada de EventoITCH.')
  const version = versionSesion
  config._versionSesion = version
  config.signal = config.signal ? AbortSignal.any([config.signal, cancelacion.signal]) : cancelacion.signal
  config.headers.delete('Authorization')
  if (!['get', 'head', 'options'].includes((config.method || 'get').toLowerCase())) {
    const token = await obtenerCsrf()
    if (version !== versionSesion) throw new axios.CanceledError()
    config.headers.set(token.headerName, token.csrfToken)
  }
  return config
})
http.interceptors.response.use(response => {
  if (response.config._versionSesion !== versionSesion) throw new axios.CanceledError()
  if (['/sesion/login', '/sesion/logout'].includes(response.config.url)) csrf = null
  if (!['get', 'head', 'options'].includes(response.config.method)) {
    window.dispatchEvent(new Event('eventoitch:limpiar-datos'))
  }
  return response
}, error => {
  if (error.config?._versionSesion !== undefined && error.config._versionSesion !== versionSesion) return Promise.reject(new axios.CanceledError())
  if (error.response?.status === 403) csrf = null // Renovar en el siguiente intento, sin repetir mutaciones.
  if (error.response?.status === 401 && !error.config?._silenciar401) {
    cancelarSolicitudes(); window.dispatchEvent(new Event('eventoitch:sesion-invalida'))
  }
  return Promise.reject(error)
})
export default http
