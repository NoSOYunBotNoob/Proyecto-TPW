import React,{useEffect,useRef,useState} from 'react';
import {request} from './api';
import {field,states} from './schemas';
import {Fields} from './Forms';
import Result from './Results';
import Drawer from './Drawer';
import {EntityName} from './Names.jsx';
import {AgendaCard,SessionCard} from './AgendaCards';
import {cleanFilters,date,format,matchesSession,sessionRows,time,title,validateFilters} from './presentation.mjs';

const optional=(name,label,type='text',options)=>({...field(name,label,type,false,options),className:'col-sm-6 col-xl-3'});
const yesNo=[{value:'true',label:'Sí'},{value:'false',label:'No'}];
const basic=[optional('nombreEvento','Nombre del evento'),optional('nombreEspacio','Nombre del espacio'),optional('estadoDisponibilidad','Estado de la agenda','select',states),optional('estadoSesion','Estado de la sesión','select',states)];
const advanced=[optional('eventoId','Folio del evento','number'),optional('espacioId','Folio del espacio','number'),optional('publicada','Agenda publicada','select',yesNo),optional('inscripcionAbierta','Inscripción abierta','select',yesNo)];

export default function AgendaWorkspace({token,onEdit,onDelete,refresh}){
 const [draft,setDraft]=useState({}),[applied,setApplied]=useState({}),[dateMode,setDateMode]=useState('range'),[timeMode,setTimeMode]=useState('range');
 const [agendas,setAgendas]=useState([]),[loading,setLoading]=useState(true),[error,setError]=useState(''),[filterError,setFilterError]=useState(''),[notice,setNotice]=useState('');
 const [page,setPage]=useState(0),[sort,setSort]=useState('date');
 const [panel,setPanel]=useState(null),[panelAgenda,setPanelAgenda]=useState(null),[panelSessions,setPanelSessions]=useState([]),[panelLoading,setPanelLoading]=useState(false),[panelError,setPanelError]=useState(''),[panelFilters,setPanelFilters]=useState({}),[panelPage,setPanelPage]=useState(0);
 const panelSequence=useRef(0);
 const [target,setTarget]=useState(null),[action,setAction]=useState(''),[change,setChange]=useState({}),[busy,setBusy]=useState(false),[actionError,setActionError]=useState('');
 const modal=useRef(null),sequence=useRef(0);
 const api=(path,options)=>request('agenda',path,{token,...options});
 async function load(){
  const seq=++sequence.current;setLoading(true);setError('');
  try{
   const result=await api(`/api/agenda?${new URLSearchParams(applied)}`);
   if(seq===sequence.current)setAgendas(Array.isArray(result)?result:[]);
  }catch(e){if(seq===sequence.current){setError(e.message);setAgendas([])}}
  finally{if(seq===sequence.current)setLoading(false)}
 }
 useEffect(()=>{load();return()=>{sequence.current++}},[token,applied,refresh]);
 const sessions=sessionRows(agendas,applied);
 let results=[...agendas];
 results.sort((a,b)=>sort==='folio'?a.id-b.id:sort==='event'?a.eventoId-b.eventoId||a.id-b.id:sort==='state'?String(a.estadoDisponibilidad).localeCompare(String(b.estadoDisponibilidad))||a.id-b.id:String(a.fecha||a.fechaInicioEfectiva||a.fechaInicio||'9999').localeCompare(String(b.fecha||b.fechaInicioEfectiva||b.fechaInicio||'9999'))||String(a.horaInicio).localeCompare(String(b.horaInicio))||a.id-b.id);
 const pages=Math.max(1,Math.ceil(results.length/15)),safePage=Math.min(page,pages-1),visible=results.slice(safePage*15,safePage*15+15);
 function apply(e){e.preventDefault();const values=cleanFilters(draft),message=validateFilters(values);setFilterError(message);if(message)return;setApplied(values);setPage(0);closePanel()}
 function removeFilter(key){const next={...applied};delete next[key];if(key==='horaInicio'||key==='horaFin'){delete next.horaInicio;delete next.horaFin}setDraft(next);setApplied(next);setPage(0)}
 function closePanel(){setPanel(null);panelSequence.current++;}
 async function loadPanel(agenda){
  const seq=++panelSequence.current;setPanelLoading(true);setPanelError('');setPanelSessions([]);
  try{const data=await api('/api/agenda/'+agenda.id+'/sesiones');if(seq===panelSequence.current)setPanelSessions(Array.isArray(data)?data:[])}
  catch(e){if(seq===panelSequence.current)setPanelError(e.message)}
  finally{if(seq===panelSequence.current)setPanelLoading(false)}
 }
 function showSessions(agenda=null){setPanelAgenda(agenda);setPanel('sessions');setPanelFilters({});setPanelPage(0);setPanelError('');if(agenda)loadPanel(agenda);else{panelSequence.current++;setPanelLoading(false)}}
 function showDetail(agenda){setPanelAgenda(agenda);setPanel('detail')}
 const panelRows=(panelAgenda?panelSessions:sessions).filter(row=>matchesSession(row,panelFilters)).sort((a,b)=>String(a.fecha).localeCompare(String(b.fecha))||String(a.horaInicio).localeCompare(String(b.horaInicio))||a.id-b.id);
 const panelPages=Math.max(1,Math.ceil(panelRows.length/8)),currentPanelPage=Math.min(panelPage,panelPages-1);
 const currentAgenda=agendas.find(a=>a.id===panelAgenda?.id)||panelAgenda;
 function begin(row,kind){setTarget(row);setAction(kind);setActionError('');setChange({fecha:row.fecha,horaInicio:time(row.horaInicio),horaFin:time(row.horaFin),estadoDisponibilidad:row.estadoDisponibilidad,motivo:''});modal.current.showModal()}
 async function submitSession(e){
  e.preventDefault();setBusy(true);setActionError('');
  try{
   const path=`/api/agenda/${target.agendaId}/sesiones/${target.fechaOriginal}`;
   if(action==='cancel')await api(path,{method:'DELETE'});
   else {
    if(change.horaFin<=change.horaInicio)throw Error('La hora de cierre debe ser posterior a la de inicio.');
    await api(path,{method:'PUT',body:{...change,revisionEsperada:target.revision??null}});
   }
   modal.current.close();setNotice(action==='cancel'?'Sesión cancelada.':'Sesión reprogramada.');await load();if(panelAgenda)await loadPanel(panelAgenda);
  }catch(e){setActionError(e.message)}finally{setBusy(false)}
 }
 return <>
  <section className="card ei-filter-panel mb-4" aria-labelledby="agenda-filters-title"><div className="card-body">
   <div className="d-flex justify-content-between align-items-start gap-3 mb-3"><div><h2 className="h5 mb-1" id="agenda-filters-title">¿Qué quieres consultar?</h2><p className="text-body-secondary mb-0">Combina filtros para encontrar agendas y sus sesiones.</p></div><span className="badge ei-status">{Object.keys(applied).length} filtros activos</span></div>
   <form onSubmit={apply}><div className="row g-3"><Fields fields={basic} value={draft} onChange={setDraft}/></div>
    <div className="row g-3 mt-1"><div className="col-lg-6"><div className="ei-filter-group"><div className="d-flex justify-content-between align-items-center gap-2 mb-2"><h3 className="h6 mb-0">Fecha de la sesión</h3><div className="ei-segment" role="group" aria-label="Tipo de filtro de fecha">{[['range','Rango'],['exact','Un día']].map(([key,label])=><button key={key} type="button" className={dateMode===key?'active':''} aria-pressed={dateMode===key} onClick={()=>{setDateMode(key);setDraft(({fecha,fechaInicio,fechaFin,...rest})=>rest)}}>{label}</button>)}</div></div><div className="row g-3"><Fields fields={dateMode==='exact'?[optional('fecha','Día','date')]:[optional('fechaInicio','Desde','date'),optional('fechaFin','Hasta','date')]} value={draft} onChange={setDraft}/></div></div></div>
    <div className="col-lg-6"><div className="ei-filter-group"><div className="d-flex justify-content-between align-items-center gap-2 mb-2"><h3 className="h6 mb-0">Horario de la sesión</h3><div className="ei-segment" role="group" aria-label="Tipo de filtro de horario">{[['range','Intervalo'],['exact','A una hora']].map(([key,label])=><button key={key} type="button" className={timeMode===key?'active':''} aria-pressed={timeMode===key} onClick={()=>{setTimeMode(key);setDraft(({hora,horaInicio,horaFin,...rest})=>rest)}}>{label}</button>)}</div></div><div className="row g-3"><Fields fields={timeMode==='exact'?[optional('hora','En curso a las','time')]:[optional('horaInicio','Desde','time'),optional('horaFin','Hasta','time')]} value={draft} onChange={setDraft}/></div></div></div></div>
    <details className="ei-advanced mt-3"><summary>Más filtros: folios, publicación e inscripción</summary><div className="row g-3 mt-1"><Fields fields={advanced} value={draft} onChange={setDraft}/></div></details>
    {filterError&&<div className="alert alert-danger mt-3" role="alert">{filterError}</div>}
    <div className="ei-actions mt-3 align-items-center"><button className="btn btn-primary" disabled={loading}>Buscar agendas y sesiones</button><button className="btn btn-outline-secondary" type="button" onClick={()=>{setDraft({});setApplied({});setFilterError('');setPage(0);closePanel()}}>Limpiar filtros</button><span className="form-text ms-lg-auto">Las horas buscan sesiones que coincidan con el intervalo.</span></div>
   </form>
  </div></section>
  {!!Object.keys(applied).length&&<div className="ei-actions mb-3" aria-label="Filtros aplicados">{Object.entries(applied).map(([key,value])=><button className="ei-filter-chip" key={key} onClick={()=>removeFilter(key)} aria-label={`Quitar filtro ${title(key)}`}>{title(key)}: {['publicada','inscripcionAbierta'].includes(key)?(value==='true'?'Sí':'No'):key==='estadoSesion'?format('estado',value):format(key,value)} <span aria-hidden="true">×</span></button>)}</div>}
  {error&&<div className="alert alert-danger" role="alert">{error}</div>}{notice&&<div className="alert alert-success alert-dismissible" role="status">{notice}<button className="btn-close" aria-label="Cerrar aviso" onClick={()=>setNotice('')}/></div>}
  <section aria-label="Resultados de agendas" className="ei-agendas-results">
   <div className="ei-results-header mb-3"><div><h2 className="h5 mb-1">Agendas <span className="badge ei-status">{agendas.length}</span></h2><span className="text-body-secondary">{sessions.length} sesiones coinciden con tu búsqueda</span></div><div className="ei-actions align-items-center"><button className="btn btn-outline-primary" disabled={loading||!sessions.length} onClick={()=>showSessions()}>Ver sesiones de la búsqueda</button><label className="visually-hidden" htmlFor="agenda-sort">Ordenar agendas</label><select id="agenda-sort" className="form-select form-select-sm" value={sort} onChange={e=>{setSort(e.target.value);setPage(0)}}><option value="date">Fecha más próxima</option><option value="folio">Folio ascendente</option><option value="event">Evento</option><option value="state">Estado</option></select><button className="btn btn-outline-secondary" disabled={loading} onClick={load}>Actualizar</button></div></div>
   {loading?<div className="card ei-empty" role="status"><span className="spinner-border spinner-border-sm me-2"/>Buscando agendas…</div>:!results.length?<div className="card ei-empty"><h3 className="h5">No se encontraron agendas</h3><p className="mb-0">Prueba con otras fechas o elimina alguno de los filtros.</p></div>:<div className="ei-agenda-grid">{visible.map(agenda=><AgendaCard key={agenda.id} agenda={agenda} onSessions={showSessions} onDetail={showDetail} onEdit={onEdit} onDelete={onDelete}/>)}</div>}
   <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mt-4"><span className="text-body-secondary" role="status">{loading?'Consultando…':<>{results.length?safePage*15+1:0}–{Math.min((safePage+1)*15,results.length)} de {results.length} agendas</>}</span><div className="ei-actions align-items-center"><button className="btn btn-sm btn-outline-secondary" disabled={safePage===0||loading} onClick={()=>setPage(safePage-1)}>Anterior</button><span>Página {safePage+1} de {pages}</span><button className="btn btn-sm btn-outline-secondary" disabled={safePage>=pages-1||loading} onClick={()=>setPage(safePage+1)}>Siguiente</button></div></div>
  </section>
  <Drawer open={panel!==null} onClose={closePanel} wide={panel==='sessions'} title={panel==='detail'?'Detalle de agenda':panelAgenda?'Sesiones de la agenda':'Sesiones de la búsqueda'} subtitle={panelAgenda?<><EntityName type="eventoId" id={panelAgenda.eventoId}/> · Agenda #{panelAgenda.id}</>:'Sesiones que coinciden con los filtros de la búsqueda'}>
   {panel==='detail'?<><AgendaSummary agenda={currentAgenda}/><button className="btn btn-primary mt-4" onClick={()=>onEdit(currentAgenda)}>Editar agenda</button><button className="btn btn-outline-primary ms-2 mt-4" onClick={()=>showSessions(currentAgenda)}>Ver sesiones</button></>:<>
    <div className="ei-context mb-3">{panelAgenda?'Aquí puedes consultar todas las sesiones de esta agenda y filtrar por fecha o estado.':'Estos resultados conservan los filtros de tu búsqueda de agendas.'}</div>
    <div className="card mb-3"><div className="card-body"><div className="row g-3"><Fields fields={[{...optional('fecha','Fecha','date'),className:'col-sm-6'},{...optional('estadoSesion','Estado de la sesión','select',states),className:'col-sm-6'}]} value={panelFilters} onChange={value=>{setPanelFilters(value);setPanelPage(0)}}/></div><button className="btn btn-sm btn-link mt-2 px-0" onClick={()=>{setPanelFilters({});setPanelPage(0)}}>Limpiar filtros de sesiones</button></div></div>
    {panelError&&<div className="alert alert-danger" role="alert">{panelError}<button className="btn btn-sm btn-outline-danger d-block mt-2" onClick={()=>loadPanel(panelAgenda)}>Reintentar</button></div>}
    {panelLoading?<div className="ei-empty" role="status"><span className="spinner-border spinner-border-sm me-2"/>Cargando sesiones…</div>:!panelRows.length?<div className="ei-empty">No hay sesiones para esta consulta.</div>:<><p className="text-body-secondary" role="status">{panelRows.length} sesiones encontradas</p><div className="ei-session-grid">{panelRows.slice(currentPanelPage*8,currentPanelPage*8+8).map(session=><SessionCard key={session.id} session={session} showEvent={!panelAgenda} onEdit={row=>begin(row,'edit')} onCancel={row=>begin(row,'cancel')}/>)}</div><div className="ei-actions justify-content-between align-items-center mt-4"><button className="btn btn-outline-secondary" disabled={currentPanelPage===0} onClick={()=>setPanelPage(currentPanelPage-1)}>Anterior</button><span>Página {currentPanelPage+1} de {panelPages}</span><button className="btn btn-outline-secondary" disabled={currentPanelPage>=panelPages-1} onClick={()=>setPanelPage(currentPanelPage+1)}>Siguiente</button></div></>}
   </>}
  </Drawer>
  <dialog ref={modal} className="ei-dialog" aria-labelledby="session-dialog-title" onCancel={e=>{if(busy)e.preventDefault()}}><form onSubmit={submitSession}><div className="card-header d-flex justify-content-between align-items-center"><h2 className="h5 mb-0" id="session-dialog-title">{action==='cancel'?'Cancelar':'Modificar'} sesión #{target?.id}</h2><button type="button" className="btn-close" aria-label="Cerrar" disabled={busy} onClick={()=>modal.current.close()}/></div><div className="card-body"><p className="ei-context">Agenda #{target?.agendaId} · {date(target?.fecha)} · {time(target?.horaInicio)} – {time(target?.horaFin)}</p>{action==='cancel'?<p>La sesión quedará cancelada y se procesarán sus dependencias. Confirma que deseas cancelarla.</p>:<div className="row g-3"><Fields fields={[field('fecha','Nueva fecha','date'),field('estadoDisponibilidad','Estado','select',true,states),field('horaInicio','Hora de inicio','time'),field('horaFin','Hora de cierre','time'),{...field('motivo','Motivo del cambio','text',false),maxLength:500,className:'col-12'}]} value={change} onChange={setChange}/></div>}{actionError&&<div className="alert alert-danger mt-3" role="alert">{actionError}</div>}</div><div className="card-footer ei-actions justify-content-end"><button className="btn btn-outline-secondary" type="button" disabled={busy} onClick={()=>modal.current.close()}>Volver</button><button className={`btn ${action==='cancel'?'btn-danger':'btn-primary'}`} disabled={busy}>{busy?'Guardando…':action==='cancel'?'Confirmar cancelación':'Guardar cambios'}</button></div></form></dialog>
 </>;
}

function AgendaSummary({agenda}){
 const {sesiones,...summary}=agenda;
 return <div className="p-2"><h3 className="h6 mb-3">Información de la agenda #{agenda.id}</h3><Result data={summary}/></div>;
}
