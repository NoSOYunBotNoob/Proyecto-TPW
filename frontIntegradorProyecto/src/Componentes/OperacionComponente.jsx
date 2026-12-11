import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Panel from './comunes/PanelLateral';
import useArchivo from './comunes/useArchivo';
import Confirmacion from './comunes/Confirmacion';
import { obtenerIdentidad } from '../services/SesionService';
import { field, schemas } from './operacion/schemas';
import { request } from './operacion/api';
import { useAccess } from './operacion/accessContext';
import { Fields, AgendaFields } from './operacion/Forms';
import AgendaWorkspace from './operacion/AgendaWorkspace';
import RecordsWorkspace from './operacion/RecordsWorkspace';
import Tools from './operacion/Tools';
import Result from './operacion/Results';
import {
  construirAgendaInicial,
  normalizarFechaHoraApi,
  normalizarHoraApi,
  validarAgenda,
} from './operacion/validacionAgenda';
import ParticipacionEstudiante from './ParticipacionEstudiante';
import ProgramacionPublica from './ProgramacionPublica';
import SolicitudesParticipacionPanel from './operacion/SolicitudesParticipacionPanel';
export default function OperacionComponente({ service }) {
  const access = useAccess();
  const [gestion, setGestion] = useState(false);
  if (service === 'inscripciones' && access.canParticipate) return <>
    {access.staff && <div className='ei-role-switch' role='group' aria-label='Modo de inscripciones'><button className={'btn btn-sm ' + (!gestion ? 'btn-primary' : 'btn-outline-primary')} aria-pressed={!gestion} onClick={() => setGestion(false)}>Mi participación</button><button className={'btn btn-sm ' + (gestion ? 'btn-primary' : 'btn-outline-primary')} aria-pressed={gestion} onClick={() => setGestion(true)}>Gestionar participantes</button></div>}
    {gestion && access.staff ? <OperacionGestion service={service} /> : <ParticipacionEstudiante />}
  </>;
  if (service === 'agenda' && !access.staff) return <ProgramacionPublica />;
  if (service === 'qr' && !access.staff) return <main className='ei-main'><Cabecera titulo='Registrar mi asistencia' descripcion='Escanea el código de tu sesión para confirmar tu asistencia.' /><Tools service='qr' api={(path, options) => request('qr', path, options)} /></main>;
  return <OperacionGestion service={service} />;
}
function OperacionGestion({
  service
}) {
  const [params] = useSearchParams(),
    schema = schemas[service],
    access = useAccess(),
    identidad = obtenerIdentidad(),
    sessionKey = identidad.usuarioId + ':' + identidad.expiraEn;
  const initialFilters = Object.fromEntries(['eventoId', 'agendaId'].filter(k => params.get(k)).map(k => [k, params.get(k)]));
  const [revision, setRevision] = useState(0),
    [tab, setTab] = useState(service === 'qr' && !access.staff ? 'tools' : 'list'),
    [edit, setEdit] = useState(null),
    [abierto, setAbierto] = useState(false),
    [form, setForm] = useState({}),
    [detalle, setDetalle] = useState(null),
    [baja, setBaja] = useState(null),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [busy, setBusy] = useState(false);
  const api = (path, options) => request(service, path, options),
    registro = detalle?.codigoQr || detalle;
  const canCreate = service !== 'inscripciones' && access.staff;
  const gestionar = row => row && access.staff && access.canManageEvent(row.eventoId);
  const cancelar = row => gestionar(row) || service === 'inscripciones' && access.student && String(row?.estudianteId) === String(identidad.usuarioId);
  const lectura = useRef(0);
  useEffect(() => { const invalidar = () => { lectura.current += 1 }; return invalidar }, []);
  const { url: imagen, error: imagenError, abrir: abrirImagen, cerrar: cerrarImagen } = useArchivo();
  function abrir(row) {
    if (row ? !gestionar(row) : !canCreate) return;
    lectura.current += 1;
    cerrarImagen();
    setDetalle(null);
    setEdit(row);
    setForm(row ? {
      ...row,
      ...(service === 'agenda' ? {
        horaInicio: normalizarHoraApi(row.horaInicio),
        horaFin: normalizarHoraApi(row.horaFin),
        inscripcionInicio: normalizarFechaHoraApi(row.inscripcionInicio),
        inscripcionFin: normalizarFechaHoraApi(row.inscripcionFin),
        estadoDisponibilidad: 'RESERVADO',
        publicada: true,
      } : {})
    } : service === 'agenda' ? construirAgendaInicial('', initialFilters) : {
      ...initialFilters,
      estadoDisponibilidad: 'RESERVADO',
      publicada: true,
      ...(service === 'inscripciones' ? {
        estudianteId: access.ownStudentId
      } : {})
    });
    setError('');
    setAbierto(true);
  }
  async function guardar(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const body = Object.fromEntries([...schema.fields, ...(service === 'inscripciones' && edit ? [field('estado', 'Estado solicitado', 'select', true, ['INSCRITO', 'EN_LISTA_ESPERA', 'CANCELADO'])] : [])].filter(f => form[f.name] !== '' && form[f.name] != null).map(f => [f.name, f.type === 'number' ? Number(form[f.name]) : form[f.name]]));
      if (service === 'inscripciones' && !edit) body.estudianteId = Number(identidad.usuarioId);
      if (service === 'agenda') {
        body.horaInicio = normalizarHoraApi(body.horaInicio);
        body.horaFin = normalizarHoraApi(body.horaFin);
        body.inscripcionInicio = normalizarFechaHoraApi(body.inscripcionInicio);
        body.inscripcionFin = normalizarFechaHoraApi(body.inscripcionFin);
        body.estadoDisponibilidad = 'RESERVADO';
        body.publicada = true;
        const errores = validarAgenda(body, edit, true);
        if (Object.keys(errores).length) throw Error(Object.values(errores).join(' '));
      }
      if (service !== 'inscripciones' && !access.canManageEvent(body.eventoId) || edit && !gestionar(edit)) throw Error('El evento no está a tu cargo.');
      await api(schema.path + (edit ? '/' + edit.id : ''), {
        method: edit ? 'PUT' : 'POST',
        body
      });
      setAbierto(false);
      setDetalle(null);
      setRevision(n => n + 1);
      setAviso('Cambios guardados.');
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function consultar(row) { const seq=++lectura.current; setError(''); cerrarImagen(); try { const result=await api(schema.path+'/'+row.id); if(seq===lectura.current)setDetalle(result); } catch(e) { if(seq===lectura.current)setError(e.message); } }
  async function verImagen(row) { lectura.current += 1; if(await abrirImagen(() => api(schema.path+'/'+row.id+'/imagen',{binary:true})))setDetalle(row); }
  async function eliminar() {
    setBusy(true);
    setError('');
    try {
      if (!cancelar(baja)) throw Error('No puedes modificar este registro.');
      await api(schema.path + '/' + baja.id, {
        method: 'DELETE'
      });
      setBaja(null);
      setDetalle(null);
      setRevision(n => n + 1);
      setAviso('Registro dado de baja.');
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  const fields = [...schema.fields, ...(service === 'inscripciones' && edit ? [field('estado', 'Estado solicitado', 'select', true, ['INSCRITO', 'EN_LISTA_ESPERA', 'CANCELADO'])] : [])].map(f => f.name === 'eventoId' ? {
    ...f,
    managedOnly: service !== 'inscripciones',
    disabled: Boolean(edit)
  } : f.name === 'estudianteId' ? {
    ...f,
    fixed: Boolean(edit),
    own: !edit
  } : f);
  return <main className='ei-main'><Cabecera titulo={schema.title} descripcion={schema.subtitle}>{canCreate && <button className='btn btn-primary' onClick={() => abrir(null)}>Crear {schema.singular}</button>}</Cabecera>{aviso && <p className='alert alert-success' role='status'>{aviso}</p>}{imagenError&&<p className='alert alert-danger' role='alert'>{imagenError}</p>}{error && !abierto && !baja && <p className='alert alert-danger' role='alert'>{error}</p>}
 <div className='ei-workspace-tabs' role='group' aria-label='Vistas'>{(service !== 'qr' || access.staff) && <button className={tab === 'list' ? 'active' : ''} onClick={() => setTab('list')}>Registros</button>}{service === 'inscripciones' && access.staff && <button className={tab === 'solicitudes' ? 'active' : ''} onClick={() => setTab('solicitudes')}>Solicitudes de participación</button>}<button className={tab === 'tools' ? 'active' : ''} onClick={() => setTab('tools')}>{service === 'qr' ? 'Asistencia y generación' : 'Herramientas'}</button></div>
 {tab === 'list' && (service !== 'qr' || access.staff) && (service === 'agenda' ? <AgendaWorkspace key={service + params.toString()} sessionKey={sessionKey} refresh={revision} initialFilters={initialFilters} onEdit={abrir} onDelete={row => {
      if (gestionar(row)) {
        setError('');
        setBaja(row);
      }
    }} /> : <RecordsWorkspace key={service + params.toString()} service={service} sessionKey={sessionKey} refresh={revision} initialFilters={initialFilters} onDetail={consultar} onImage={verImagen} onCreate={canCreate ? () => abrir(null) : undefined} />)}
 {tab === 'solicitudes' && service === 'inscripciones' && access.staff && <SolicitudesParticipacionPanel initialEventoId={initialFilters.eventoId || ''} />}
 {tab === 'tools' && <Tools service={service} api={api} />}
 <Panel open={abierto} title={(edit ? 'Editar ' : 'Crear ') + schema.singular} onClose={() => {
      if (!busy) setAbierto(false);
    }}><form onSubmit={guardar}><fieldset disabled={busy} className='border-0 p-0'>{service === 'agenda' ? <AgendaFields fields={fields} value={form} onChange={value => { setForm(value); setError('') }} editing={edit} /> : <div className='row g-3'><Fields fields={fields} value={form} onChange={setForm} /></div>}{error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}<button className='btn btn-primary mt-3' disabled={service === 'agenda' && Object.keys(validarAgenda(form, edit)).length > 0}>Guardar</button></fieldset></form></Panel>
 <Panel open={Boolean(detalle)} title={'Detalle de ' + schema.singular} onClose={() => {
      setDetalle(null);
      lectura.current += 1;
      cerrarImagen();
    }} footer={registro?.id ? <div className='ei-actions'>{gestionar(registro) && <button className='btn btn-primary' onClick={() => {
        abrir(registro);
        setDetalle(null);
      }}>Editar</button>}{cancelar(registro) && <button className='btn btn-outline-danger' onClick={() => {
        setError('');
        setBaja(registro);
      }}>{service === 'inscripciones' ? 'Cancelar inscripción' : 'Dar de baja'}</button>}</div> : null}>{imagen ? <><img src={imagen} className='ei-qr' alt='Código QR de la sesión' /><a className='btn btn-primary d-block mt-3' href={imagen} download='sesion-qr.png'>Descargar PNG</a></> : <Result data={detalle} />}</Panel>
 <Confirmacion abierto={Boolean(baja)} titulo={service === 'inscripciones' ? 'Cancelar inscripción' : 'Dar de baja registro'} mensaje={service === 'inscripciones' ? '¿Quieres cancelar esta inscripción? Se liberará su lugar.' : '¿Quieres dar de baja este registro?'} error={error} ocupado={busy} onCerrar={() => setBaja(null)} onConfirmar={eliminar} /></main>;
}
