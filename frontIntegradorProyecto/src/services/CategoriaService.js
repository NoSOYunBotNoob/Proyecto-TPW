import http from './HttpClient'
const BASE = '/categorias/api/categoria'
export const listCategorias = () => http.get(BASE)
export const getCategoria = id => http.get(`${BASE}/${id}`)
export const buscarCategorias = nombre => http.get(`${BASE}/buscar`, { params: { nombre } })
export const guardarCategoria = datos => http.post(BASE, datos)
export const updateCategoria = (id, datos) => http.put(`${BASE}/${id}`, datos)
export const deleteCategoria = id => http.delete(`${BASE}/${id}`)
