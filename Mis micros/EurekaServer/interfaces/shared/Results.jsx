import AgendaSchedule from './AgendaSchedule.jsx';
import React from 'react';
import {title,format} from './presentation.mjs';
import {EntityName} from './Names.jsx';
import {isNamedRelation} from './names.mjs';

const isInscription=row=>row&&Object.hasOwn(row,'estudianteId')&&Object.hasOwn(row,'estado')&&Object.hasOwn(row,'agendaId');
const isQr=row=>row&&Object.hasOwn(row,'eventoId')&&Object.hasOwn(row,'fechaEvento')&&Object.hasOwn(row,'fechaGeneracion');
const hidden=new Set(['codigoHash','qrImagenBase64Url','revision','eliminado','fechaEliminacion']);
export function Value({name,value}){
 if(value==null||value==='')return <span className="text-body-secondary">—</span>;
 if(isNamedRelation(name))return <EntityName type={name} id={value}/>;
 if(name==='estado'||name==='estadoDisponibilidad')return <span className={`badge ${value==='CANCELADO'?'ei-status-danger':['EN_LISTA_ESPERA','POSPUESTO'].includes(value)?'ei-status-warning':value==='BLOQUEADO'?'ei-status-neutral':'ei-status'}`}>{format(name,value)}</span>;
 if(name==='publicada')return <span className={`badge ${value?'ei-status':'text-bg-light'}`}>{format(name,value)}</span>;
 if(typeof value==='object')return <Result data={value}/>;
 return <span className={name==='token'?'ei-token':undefined}>{format(name,value)}</span>;
}
export function DataTable({rows,columns,caption,actions}){
 if(!rows.length)return <div className="ei-empty">No hay resultados para esta consulta.</div>;
 return <div className="table-responsive"><table className="table table-hover mb-0"><caption className="visually-hidden">{caption||'Resultados de la consulta'}</caption><thead><tr>{columns.map(c=><th scope="col" key={c}>{title(c)}</th>)}{actions&&<th scope="col">Acciones</th>}</tr></thead><tbody>{rows.map((row,index)=><tr key={row.id??index}>{columns.map(c=><td key={c}>{c==='agendaId'&&isInscription(row)?<AgendaSchedule id={row[c]}/>:<Value name={c} value={row[c]}/>}</td>)}{actions&&<td>{actions(row)}</td>}</tr>)}</tbody></table></div>;
}
export default function Result({data}){
 if(data==null)return null;
 if(Array.isArray(data)){
  if(!data.length)return <div className="ei-empty">No hay resultados para esta consulta.</div>;
  if(data.every(v=>v&&typeof v==='object'&&!Array.isArray(v))){
   const columns=[...new Set(data.flatMap(Object.keys))].filter(k=>!hidden.has(k)&&!(k==='id'&&data.every(isInscription))&&!(['id','agendaId'].includes(k)&&data.every(isQr))&&!data.some(v=>v[k]&&typeof v[k]==='object'));
   return <DataTable rows={data} columns={columns}/>;
  }
  return <ul className="list-group list-group-flush">{data.map((v,i)=><li className="list-group-item" key={i}><Result data={v}/></li>)}</ul>;
 }
 if(typeof data!=='object')return <p className="mb-0">{typeof data==='boolean'?(data?'Sí':'No'):String(data)}</p>;
 const entries=Object.entries(data).filter(([k])=>!hidden.has(k)&&!(k==='id'&&isInscription(data))&&!(['id','agendaId'].includes(k)&&isQr(data)));
 const simple=entries.filter(([,v])=>v===null||typeof v!=='object');
 const nested=entries.filter(([,v])=>v&&typeof v==='object');
 return <div className="ei-result"><dl className="ei-facts">{simple.map(([k,v])=><div key={k}><dt>{k==='agendaId'&&isInscription(data)?'Horario de la agenda':title(k)}</dt><dd>{k==='agendaId'&&isInscription(data)?<AgendaSchedule id={v}/>:<Value name={k} value={v}/>}</dd></div>)}</dl>{nested.map(([k,v])=><section className="mt-4" key={k}><h3 className="h6">{title(k)}</h3><Result data={v}/></section>)}</div>;
}
