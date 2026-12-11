import { obtenerIdentidad, tieneRol } from '../../services/SesionService';
const endpoints = {
  eventoId: ['eventos', '/api/evento/'],
  espacioId: ['espacios', '/api/espacio/'],
  estudianteId: ['usuarios', '/api/usuarios/']
};
export const isNamedRelation = key => Object.hasOwn(endpoints, key);
export function extractName(key, data, id) {
  if (key === 'estudianteId') {
    const user = data?.usuario || data;
    if (String(user?.usuarioId) !== String(id)) return '';
    return [user.nombre, user.apellidos].filter(Boolean).join(' ');
  }
  return data?.nombre || data?.titulo || '';
}
export function createNameResolver(call, revision = 0) {
  const pending = new Map();
  return (key, id) => {
    const cacheKey = revision + ':' + key + ':' + id;
    if (!endpoints[key] || !Number.isSafeInteger(Number(id)) || Number(id) <= 0) return Promise.resolve({
      label: 'Nombre no disponible',
      status: 'missing'
    });
    if (key === 'estudianteId' && !tieneRol('ROLE_ADMINISTRADOR') && String(id) !== String(obtenerIdentidad().usuarioId)) return Promise.resolve({
      label: 'Estudiante #' + id,
      status: 'restricted'
    });
    if (!pending.has(cacheKey)) {
      if (pending.size >= 150) pending.delete(pending.keys().next().value);
      const [service, path] = endpoints[key];
      const uri = key === 'estudianteId' && !tieneRol('ROLE_ADMINISTRADOR') ? '/api/usuarios/me' : path + id;
      pending.set(cacheKey, call(service, uri).then(data => ({
        label: extractName(key, data, id) || 'Registro #' + id,
        status: 'ready'
      })).catch(() => {
        pending.delete(cacheKey);
        return ({
        label: (key === 'estudianteId' ? 'Estudiante' : 'Registro') + ' #' + id,
        status: 'missing'
      }); }));
    }
    return pending.get(cacheKey);
  };
}
