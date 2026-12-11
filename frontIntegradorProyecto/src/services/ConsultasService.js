import axios from 'axios'
import http, { obtenerVersionSesion } from './HttpClient'

// Solo memoria de esta pestaña. No se cachean sesión, documentos ni datos operativos.
const catalogos = /^\/(?:eventos\/api\/evento(?:\/\d+)?|categorias\/api\/categoria(?:\/\d+)?|espacios\/api\/(?:espacio|tipoEspacio)(?:\/\d+)?|usuarios\/api\/usuarios\/organizadores)$/
const cache = new Map(), pendientes = new Map()
let generacion = 0
window.addEventListener('eventoitch:limpiar-datos', () => {
  generacion += 1
  cache.clear()
  // Las peticiones previas pueden terminar para su consumidor, pero no repoblar caché.
  pendientes.clear()
})
function entregar(pendiente, signal, version) {
  const promesa = pendiente.then(datos => {
    if (version !== obtenerVersionSesion()) throw new axios.CanceledError()
    return datos
  })
  if (!signal) return promesa
  if (signal.aborted) return Promise.reject(new axios.CanceledError())
  return new Promise((resolve, reject) => {
    const cancelar = () => reject(new axios.CanceledError())
    signal.addEventListener('abort', cancelar, { once: true })
    promesa.then(value => { if (!signal.aborted) resolve(value) }, reject)
      .finally(() => signal.removeEventListener('abort', cancelar))
  })
}
export function consultarJson(url, signal, refrescar = false) {
  if (signal?.aborted) return Promise.reject(new axios.CanceledError())
  const version = obtenerVersionSesion(), generacionActual = generacion
  const key = version + ':' + url
  if (refrescar) cache.delete(key)
  const guardado = cache.get(key)
  if (guardado?.vence > Date.now()) return entregar(Promise.resolve(guardado.datos), signal, version)
  cache.delete(key)
  if (!pendientes.has(key)) {
    // Cancelación de un consumidor no cancela la consulta compartida de otro.
    // HttpClient sí cancela todas al cambiar de cuenta; timeout limita las restantes.
    const promesa = http.get(url).then(({ data }) => {
      const datos = data === '' ? null : data
      if (version !== obtenerVersionSesion()) throw new axios.CanceledError()
      if (catalogos.test(url) && generacionActual === generacion) {
        if (cache.size >= 40) cache.delete(cache.keys().next().value)
        cache.set(key, { datos, vence: Date.now() + 15000 })
      }
      return datos
    }).finally(() => { if (pendientes.get(key) === promesa) pendientes.delete(key) })
    pendientes.set(key, promesa)
  }
  return entregar(pendientes.get(key), signal, version)
}
