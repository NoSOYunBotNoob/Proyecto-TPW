import { datos } from './DominioService'
export const consultarClima=eventoId=>datos('clima','/api/clima/consultar',{method:'POST',body:{eventoId:Number(eventoId)}})
export const eliminarConsultaClima=id=>datos('clima','/api/clima/'+id,{method:'DELETE'})
export const evaluarClimaSesion=sesionId=>datos('agenda','/api/agenda/sesiones/'+sesionId+'/evaluar-clima',{method:'POST'})
