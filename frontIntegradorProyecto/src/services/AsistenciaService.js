import { datos } from './DominioService'
const BASE='/api/asistencia'
export const guardarAsistencia=body=>datos('asistencia',BASE,{method:'POST',body})
export const corregirAsistencia=(id,body)=>datos('asistencia',BASE+'/'+id,{method:'PUT',body})
export const eliminarAsistencia=id=>datos('asistencia',BASE+'/'+id,{method:'DELETE'})
export const resumenAsistencia=(evento,estudiante)=>datos('asistencia',BASE+'/evento/'+evento+'/estudiante/'+estudiante+'/resumen')
