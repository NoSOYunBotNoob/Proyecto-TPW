import { useEffect, useId, useState } from 'react';
import { request } from './api';
import { useCatalogKey } from './namesContext';
import { date, time, readable } from './presentation.mjs';
import { useAccess } from './accessContext';
function collection(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  throw Error('No se pudieron cargar las opciones. Intenta de nuevo.');
}
function recordId(row, kind) {
  return kind === 'estudianteId' ? row.usuario?.usuarioId : row.id;
}
function recordLabel(row, kind) {
  return kind === 'estudianteId' ? [row.usuario?.nombre, row.usuario?.apellidos].filter(Boolean).join(' ') + (row.numeroControl ? ` · ${row.numeroControl}` : '') : row.titulo || row.nombre || '';
}
function resetRelations(value, event) {
  return {
    ...value,
    eventoId: event,
    agendaId: '',
    fechaEvento: '',
    sesionId: ''
  };
}
function useCatalog(service, path) {
  const sessionKey = useCatalogKey(),
    key = sessionKey + '|' + service + '|' + path,
    [state, setState] = useState({
      rows: [],
      loading: false,
      error: ''
    }),
    [retry, setRetry] = useState(0);
  useEffect(() => {
    let active = true;
    if (sessionKey && path) request(service, path, {
      sessionKey
    }).catch(error => {
      if (service === 'usuarios' && path === '/api/estudiantes' && error.status === 403) return request('usuarios', '/api/estudiantes/me', {
        sessionKey
      }).then(row => [row]);
      throw error;
    }).then(data => {
      if (active) setState({
        key,
        rows: collection(data),
        loading: false,
        error: ''
      });
    }).catch(error => {
      if (active) setState({
        key,
        rows: [],
        loading: false,
        error: error.message
      });
    });
    return () => {
      active = false;
    };
  }, [sessionKey, service, path, retry, key]);
  return {
    ...(state.key === key ? state : {
      rows: [],
      loading: Boolean(sessionKey && path),
      error: ''
    }),
    retry: () => setRetry(x => x + 1)
  };
}
export function RelationField({
  field: f,
  value,
  onChange
}) {
  const {
    ownStudentId,
    staff,
    admin
  } = useAccess();
  const fieldId = useId();
  if (f.name === 'estudianteId' && f.fixed) return <div className='col-md-6'><label className='form-label' htmlFor={fieldId}>Estudiante</label><input id={fieldId} className='form-control' readOnly value={value.estudianteNombre || ('Estudiante #' + value.estudianteId)} /></div>;
  if (f.name === 'estudianteId' && staff && !admin && !f.own) return <div className='col-md-6'><label className='form-label' htmlFor={fieldId}>{f.label}</label><input id={fieldId} className='form-control' type='number' min='1' required={f.required} value={value.estudianteId ?? ''} onChange={e => onChange({
      ...value,
      estudianteId: e.target.value
    })} /><p className='form-text'>Selecciona al participante desde las inscripciones del evento.</p></div>;
  if (f.name === 'estudianteId' && ownStudentId) return <OwnStudent field={f} value={value} onChange={onChange} studentId={ownStudentId} />;
  return <CatalogField key={String(value.eventoId) + f.name} field={f} value={value} onChange={onChange} />;
}
function OwnStudent({
  field: f,
  value,
  onChange,
  studentId
}) {
  const sessionKey = useCatalogKey(),
    id = useId(),
    [profile, setProfile] = useState(null);
  useEffect(() => {
    if (String(value.estudianteId) !== studentId) onChange({
      ...value,
      estudianteId: studentId
    });
  }, [studentId, value, onChange]);
  useEffect(() => {
    let active = true;
    request('usuarios', '/api/estudiantes/me', {
      sessionKey
    }).then(row => {
      if (active) setProfile(row);
    }).catch(() => {});
    return () => {
      active = false;
    };
  }, [sessionKey]);
  return <div className={f.className || 'col-md-6'}><label className="form-label" htmlFor={id}>Estudiante{f.required ? ' *' : ''}</label><input id={id} className="form-control" readOnly value={profile ? recordLabel(profile, 'estudianteId') || 'Mi cuenta de estudiante' : 'Mi cuenta de estudiante'} /><p className="form-text">Se utilizará tu cuenta. No puedes seleccionar otro estudiante.</p></div>;
}
function CatalogField({
  field: f,
  value,
  onChange
}) {
  const {
    canManageEvent
  } = useAccess();
  const id = useId(),
    [search, setSearch] = useState('');
  const kind = f.name,
    agenda = kind === 'agendaId',
    session = kind === 'fechaEvento' || kind === 'sesionId';
  const service = agenda || session ? 'agenda' : kind === 'eventoId' ? 'eventos' : kind === 'espacioId' ? 'espacios' : 'usuarios';
  const path = agenda ? value.eventoId ? `/api/agenda?eventoId=${encodeURIComponent(value.eventoId)}` : null : session ? value.agendaId ? `/api/agenda/${value.agendaId}/sesiones` : null : kind === 'eventoId' ? '/api/evento' : kind === 'espacioId' ? '/api/espacio' : '/api/estudiantes';
  const data = useCatalog(service, path);
  const label = agenda ? 'Agenda' : session ? 'Sesión' : kind === 'eventoId' ? 'Evento' : kind === 'espacioId' ? 'Espacio' : 'Estudiante';
  const rows = data.rows
    .filter(row => !row.eliminado && (!(kind === 'eventoId' && f.managedOnly) || canManageEvent(row.id)))
    .filter(row => kind === 'eventoId' && !f.disabled ? row.estatus !== false && !['CANCELADO', 'FINALIZADO'].includes(row.estado) : true)
    .filter(row => session ? row.estadoDisponibilidad === 'RESERVADO' : agenda ? Boolean(row.fechaInicioEfectiva) : true);
  const filtered = rows.filter(row => `${recordLabel(row, kind)} ${row.fechaInicio || ''} ${row.fechaFin || ''}`.toLocaleLowerCase().includes(search.toLocaleLowerCase()));
  const choose = val => onChange(kind === 'eventoId' ? resetRelations(value, val) : agenda ? {
    ...value,
    agendaId: val,
    fechaEvento: '',
    sesionId: ''
  } : {
    ...value,
    [kind]: val
  });
  return <div className={agenda ? 'col-12' : f.className || 'col-md-6'}>
  <label className="form-label" htmlFor={id}>{label}{f.required ? ' *' : ''}</label>
  {!agenda && !session && <input className="form-control mb-2" aria-label={`Buscar ${label.toLowerCase()} por nombre`} placeholder={`Escribe para buscar ${label.toLowerCase()}`} value={search} disabled={f.disabled} onChange={e => setSearch(e.target.value)} />}
  {data.loading && <div role="status" className="form-text"><span className="spinner-border spinner-border-sm me-2" />Cargando opciones…</div>}
  {data.error && <div className="alert alert-danger" role="alert">No se pudo cargar {label.toLowerCase()}: {data.error} <button type="button" className="btn btn-sm btn-outline-danger" onClick={data.retry}>Reintentar</button></div>}
  {agenda ? <fieldset className="ei-agenda-picker"><legend className="visually-hidden">Seleccionar agenda del evento</legend>
   {!value.eventoId && <p className="form-text">Primero selecciona un evento.</p>}
   {!f.required && value.agendaId && <button type="button" className="btn btn-sm btn-outline-secondary mb-2" onClick={() => choose('')}>Todas las agendas</button>}<div className="ei-session-grid">{filtered.map(row => {
          const selected = String(value.agendaId) === String(row.id),
            from = row.fechaInicioEfectiva || row.fechaInicio,
            to = row.fechaFinEfectiva || row.fechaFin;
          const changes = (row.sesiones || []).filter(s => !s.eliminado && s.estadoDisponibilidad === 'RESERVADO' && (s.fecha !== s.fechaOriginal || s.horaInicio !== row.horaInicio || s.horaFin !== row.horaFin));
          return <label className={`ei-agenda-option ${selected ? 'is-selected' : ''}`} key={row.id}>
     <span className="ei-agenda-option-heading"><input className="form-check-input" type="radio" name={id} required={f.required} disabled={f.disabled} value={row.id} checked={selected} onChange={() => choose(String(row.id))} /><span>{f.showFolio ? `Agenda #${row.id}` : 'Horario de la agenda'}</span>{selected && <span className="ei-agenda-option-selected">Seleccionada</span>}</span>
     <strong className="ei-agenda-option-time">{row.horaInicio && row.horaFin ? `${time(row.horaInicio)} – ${time(row.horaFin)}` : 'Horario no disponible'}</strong>
     <span className="ei-agenda-option-dates">{date(from)}{to && to !== from ? ` al ${date(to)}` : ''}</span>
     <span className="ei-agenda-option-status">{readable(row.estadoDisponibilidad || 'Sin estado')}{row.publicada ? ' · Publicada' : ''}</span>
     {changes.length > 0 && <span className="ei-agenda-option-changes"><strong>Sesiones con cambios</strong>{changes.map(s => <span key={s.id}>{date(s.fecha)} · {time(s.horaInicio)} – {time(s.horaFin)}</span>)}</span>}
    </label>;
        })}</div>
   {!filtered.length && !data.loading && !data.error && value.eventoId && <p role="status">Este evento no tiene agendas disponibles para mostrar.</p>}
  </fieldset> : <select id={id} className="form-select" required={f.required} disabled={f.disabled || data.loading || !path || Boolean(data.error)} value={value[kind] ?? ''} onChange={e => choose(e.target.value)}>
   <option value="">{session && !value.agendaId ? 'Primero selecciona una agenda' : `Seleccionar ${label.toLowerCase()}`}</option>
   {rows.filter(row => String(kind === 'fechaEvento' ? row.fecha : recordId(row, kind)) === String(value[kind]) && !filtered.includes(row)).concat(filtered).map(row => <option key={session ? row.id : recordId(row, kind)} value={kind === 'fechaEvento' ? row.fecha : recordId(row, kind)}>{session ? `${kind === 'sesionId' ? `Sesión #${row.id} · ` : ''}${row.fecha} · ${row.horaInicio} a ${row.horaFin}` : recordLabel(row, kind) || 'Sin nombre disponible'}</option>)}
  </select>}
  {!agenda && !session && !data.loading && !data.error && !filtered.length && <p role="status" className="form-text">No hay coincidencias para esta búsqueda.</p>}
  {kind === 'eventoId' && <p className="form-text">El espacio se obtiene del evento seleccionado.</p>}
 </div>;
}
