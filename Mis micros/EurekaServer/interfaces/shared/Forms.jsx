import {RelationField} from './RelationFields';
import React,{useId} from 'react';
import {readable} from './presentation.mjs';
export function Fields({fields,value,onChange}){
 const prefix=useId();
 return fields.map(f=>{
  const id=`${prefix}-${f.name}`;
  if((['eventoId','espacioId','agendaId','estudianteId','sesionId'].includes(f.name)||(f.name==='fechaEvento'&&f.required)))return <RelationField key={f.name} field={f} value={value} onChange={onChange}/>;
  return <div className={f.className||(f.type==='checkbox'?'col-12':'col-md-6')} key={f.name}>
   {f.type==='checkbox'?<div className="form-check mt-2"><input id={id} className="form-check-input" type="checkbox" checked={Boolean(value[f.name])} onChange={e=>onChange({...value,[f.name]:e.target.checked})}/><label className="form-check-label" htmlFor={id}>{f.label}</label></div>:<><label className="form-label" htmlFor={id}>{f.label}{f.required?' *':''}</label>{f.type==='select'?<select id={id} className="form-select" disabled={f.disabled} aria-describedby={f.help?`${id}-help`:undefined} required={f.required} value={value[f.name]??''} onChange={e=>onChange({...value,[f.name]:e.target.value})}><option value="">{f.placeholder||(f.required?'Seleccionar':'Sin especificar')}</option>{f.options.map(o=><option key={typeof o==='object'?o.value:o} value={typeof o==='object'?o.value:o}>{typeof o==='object'?o.label:readable(o)}</option>)}</select>:<input id={id} className="form-control" aria-describedby={f.help?`${id}-help`:undefined} placeholder={f.placeholder} type={f.type} required={f.required} disabled={f.disabled} min={f.type==='number'?(['page','revisionEsperada'].includes(f.name)?0:1):undefined} step={f.type==='number'?1:undefined} maxLength={f.maxLength} value={value[f.name]??''} onChange={e=>onChange({...value,[f.name]:e.target.value})}/>}</>}
   {f.help&&<div id={`${id}-help`} className="form-text">{f.help}</div>}
  </div>;
 });
}
export function AgendaFields({fields,value,onChange,editing}){
 const groups=[['Evento',['eventoId']],['Fechas y horario',['fechaInicio','fechaFin','horaInicio','horaFin']],['Publicación e inscripciones',['estadoDisponibilidad','publicada','inscripcionInicio','inscripcionFin']]];
 return <>{groups.map(([name,keys])=><fieldset className="ei-form-section" key={name}><legend>{name}</legend>{name==='Fechas y horario'&&<p className="form-text mt-0 mb-3">Se programa una sesión diaria dentro de este rango. Después puedes reprogramar sesiones individuales.</p>}<div className="row g-3"><Fields fields={fields.filter(f=>keys.includes(f.name)).map(f=>f.name==='eventoId'?{...f,disabled:Boolean(editing),help:editing?'El evento de una agenda existente no se puede cambiar.':'Selecciona el evento por su nombre.'}:f)} value={value} onChange={onChange}/></div></fieldset>)}</>;
}
