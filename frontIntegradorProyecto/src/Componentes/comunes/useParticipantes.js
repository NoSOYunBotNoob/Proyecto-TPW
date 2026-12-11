import useConsulta from './useConsulta';
import { lista } from './formatos';
import { tieneRol } from '../../services/SesionService';
export default function useParticipantes(eventoId) {
  const staff = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR'),
    admin = tieneRol('ROLE_ADMINISTRADOR');
  const result = useConsulta('inscripciones', staff && eventoId ? '/api/inscripciones?eventoId=' + encodeURIComponent(eventoId) : null);
  const alumnos = useConsulta('usuarios', admin && eventoId ? '/api/estudiantes' : null);
  const nombre = id => {
    const user = lista(alumnos.datos).find(r => String(r.usuario?.usuarioId) === String(id))?.usuario;
    return user ? [user.nombre, user.apellidos].join(' ') : 'Estudiante #' + id;
  };
  return {
    ...result,
    filas: lista(result.datos),
    nombre
  };
}
