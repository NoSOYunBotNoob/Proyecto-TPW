import http from './HttpClient'

const REST_API_BASE_URL = '/autenticacion/api/autenticaciones'

export const iniciarSesion = (credenciales) => http.post('/sesion/login', credenciales)
export const registrarCuenta = (datos) => http.post(`${REST_API_BASE_URL}/registro`, datos)
export const getMiAutenticacion = () => http.get(`${REST_API_BASE_URL}/me`)
export const updateMiAutenticacion = (credenciales) => http.put(`${REST_API_BASE_URL}/me`, credenciales)
export const listAutenticaciones = () => http.get(REST_API_BASE_URL)
export const getAutenticacion = (id) => http.get(`${REST_API_BASE_URL}/${id}`)
export const guardarAutenticacion = (autenticacion) => http.post(REST_API_BASE_URL, autenticacion)
export const updateAutenticacion = (id, autenticacion) => http.put(`${REST_API_BASE_URL}/${id}`, autenticacion)
export const deleteAutenticacion = (id) => http.delete(`${REST_API_BASE_URL}/${id}`)

export const aprobarCuenta = (id, aprobada) => http.put(REST_API_BASE_URL + '/' + id + '/aprobacion', { aprobada })
export const resolverSolicitud = (id, aprobada) => http.put(REST_API_BASE_URL + '/' + id + '/solicitud-organizador', { aprobada })
export const solicitarOrganizador = () => http.post(REST_API_BASE_URL + '/me/solicitud-organizador', null)
