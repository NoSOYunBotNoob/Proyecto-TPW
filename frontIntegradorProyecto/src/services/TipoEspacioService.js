import http from './HttpClient'
const BASE = '/espacios/api/tipoEspacio'
export const listTiposEspacio = () => http.get(BASE)
export const getTipoEspacio = id => http.get(`${BASE}/${id}`)
export const buscarTiposEspacio = nombre => http.get(`${BASE}/buscar`, { params: { nombre } })
export const guardarTipoEspacio = datos => http.post(BASE, datos)
export const updateTipoEspacio = (id, datos) => http.put(`${BASE}/${id}`, datos)
export const deleteTipoEspacio = id => http.delete(`${BASE}/${id}`)
