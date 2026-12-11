import http from './HttpClient'

// El catálogo es fijo; no hay CRUD ni asignación arbitraria de roles.
export const actualizarDescripcionRol = (id, descripcion) => http.put('/autenticacion/api/roles/' + id + '/descripcion', { descripcion })
