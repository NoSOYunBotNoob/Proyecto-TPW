import http from './HttpClient'

const REST_API_BASE_URL = '/usuarios/api/usuarios'

export const listUsuarios = () => http.get(REST_API_BASE_URL)
export const getMiPerfil = () => http.get(`${REST_API_BASE_URL}/me`)
export const getFoto = (id) => http.get(`${REST_API_BASE_URL}/${id}/foto`, { responseType: 'blob' })
export const guardarFoto = (id, foto) => {
  const datos = new FormData()
  datos.append('foto', foto)
  return http.put(`${REST_API_BASE_URL}/${id}/foto`, datos)
}
export const eliminarFoto = (id) => http.delete(`${REST_API_BASE_URL}/${id}/foto`)
export const guardarUsuario = (usuario) => http.post(REST_API_BASE_URL, usuario)
export const getUsuario = (id) => http.get(`${REST_API_BASE_URL}/${id}`)
export const updateUsuario = (id, usuario) => http.put(`${REST_API_BASE_URL}/${id}`, usuario)
export const deleteUsuario = (id) => http.delete(`${REST_API_BASE_URL}/${id}`)

export const getEstudiante = id => http.get('/usuarios/api/estudiantes/' + id)
export const getDocente = id => http.get('/usuarios/api/docentes/' + id)
export const guardarEstudiante = datos => http.post('/usuarios/api/estudiantes', datos)
export const guardarDocente = datos => http.post('/usuarios/api/docentes', datos)
export const updateEstudiante = (id, datos) => http.put('/usuarios/api/estudiantes/' + id, datos)
export const updateDocente = (id, datos) => http.put('/usuarios/api/docentes/' + id, datos)
