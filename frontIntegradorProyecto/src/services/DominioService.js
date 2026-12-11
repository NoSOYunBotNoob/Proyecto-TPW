import http from './HttpClient'
import { consultarJson } from './ConsultasService'
export const datos = async (servicio, ruta, opciones = {}) => {
  const { method = 'GET', body, binary = false, signal, refrescar = false } = opciones
  if (method.toUpperCase() === 'GET' && !binary) return consultarJson('/' + servicio + ruta, signal, refrescar)
  const response = await http.request({ url: '/' + servicio + ruta, method, data: body, signal, ...(binary ? { responseType: 'blob' } : {}) })
  return response.data === '' ? null : response.data
}
export const consulta = (servicio, ruta, signal, refrescar = false) => datos(servicio, ruta, { signal, refrescar })
export const mutacion = (servicio, ruta, method, body) => datos(servicio, ruta, { method, body })
