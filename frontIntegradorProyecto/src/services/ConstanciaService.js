import { datos } from './DominioService'
const BASE='/api/constancia'
export const emitirConstancia=body=>datos('constancias',BASE,{method:'POST',body})
export const editarPlantillaConstancia=(id,plantillaUsada)=>datos('constancias',BASE+'/'+id,{method:'PUT',body:{plantillaUsada}})
export const eliminarConstancia=id=>datos('constancias',BASE+'/'+id,{method:'DELETE'})
export const obtenerPdfConstancia=id=>datos('constancias',BASE+'/'+id+'/pdf',{binary:true})
