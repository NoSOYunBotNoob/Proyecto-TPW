import http from './HttpClient'
const BASE = '/espacios/api/espacio'
export const listEspacios = () => http.get(BASE)
export const getEspacio = id => http.get(`${BASE}/${id}`)
export const buscarEspacios = nombre => http.get(`${BASE}/buscar`, { params: { nombre } })
export const buscarEspaciosPorTipo = nombre => http.get(`${BASE}/buscar/tipo`, { params: { nombre } })
export const buscarEspaciosPorEstado = estado => http.get(`${BASE}/buscar/estado`, { params: { estado } })
export const buscarEspaciosPorEstatus = activo => http.get(`${BASE}/buscar/estatus`, { params: { activo } })
export const guardarEspacio = datos => http.post(BASE, datos)
export const updateEspacio = (id, datos) => http.put(`${BASE}/${id}`, datos)
export const deleteEspacio = id => http.delete(`${BASE}/${id}`)
export const getFotoEspacio = id => http.get(BASE + '/' + id + '/foto', { responseType: 'blob' })
export const guardarFotoEspacio = (id, fotoLugar) => {
    const form = new FormData()
    form.append('fotoLugar', fotoLugar)
    return http.put(`${BASE}/${id}/foto`, form)
}
