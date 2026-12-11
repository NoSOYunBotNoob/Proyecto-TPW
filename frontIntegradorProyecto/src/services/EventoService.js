import http from './HttpClient'
const BASE = '/eventos/api/evento'
export const listEventos = () => http.get(BASE)
export const getEvento = id => http.get(`${BASE}/${id}`)
export const buscarEventos = titulo => http.get(`${BASE}/buscar`, { params: { titulo } })
export const buscarEventosPorEspacio = nombre => http.get(`${BASE}/buscar/espacio`, { params: { nombre } })
export const getEspacioDeEvento = id => http.get(`${BASE}/${id}/espacio`)
export const guardarEvento = datos => http.post(BASE, datos)
export const updateEvento = (id, datos) => http.put(`${BASE}/${id}`, datos)
export const updateEstadoEvento = (id, estado) => http.put(`${BASE}/${id}/estado`, { estado })
export const deleteEvento = id => http.delete(`${BASE}/${id}`)
