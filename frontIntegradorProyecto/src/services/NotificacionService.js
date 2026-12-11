import { datos } from './DominioService'
export const crearNotificacion=body=>datos('notificaciones','/api/notificaciones',{method:'POST',body})
export const marcarNotificacionLeida=id=>datos('notificaciones','/api/notificaciones/'+id+'/leer',{method:'PUT'})
export const eliminarNotificacion=id=>datos('notificaciones','/api/notificaciones/'+id,{method:'DELETE'})
