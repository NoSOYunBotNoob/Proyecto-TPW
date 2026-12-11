import { useAccess } from './accessContext';
import { validarAgenda } from './validacionAgenda';
import { compareAgenda } from './sorting.mjs';
import { useEffect, useRef, useState, useCallback } from 'react';
import { request } from './api';
import { field, states } from './schemas';
import { Fields } from './Forms';
import Result from './Results';
import Drawer from './Drawer';
import { EntityName } from './Names.jsx';
import { AgendaCard, SessionCard } from './AgendaCards';
import { FilterHeader, FilterActions, FilterChips } from './Filters.jsx';
import { datePreset, withoutFilters } from './filters.mjs';
import { cleanFilters, date, matchesSession, sessionRows, time, validateFilters } from './presentation.mjs';
const optional = (name, label, type = 'text', options) => ({
  ...field(name, label, type, false, options),
  className: 'col-sm-6 col-xl-3',
  placeholder: type === 'select' ? 'Cualquiera' : undefined
});
const yesNo = [{
  value: 'true',
  label: 'Sí'
}, {
  value: 'false',
  label: 'No'
}];
const basic = [optional('nombreEvento', 'Nombre del evento'), optional('nombreEspacio', 'Nombre del espacio')];
const advanced = [optional('eventoId', 'Folio del evento', 'number'), optional('espacioId', 'Folio del espacio', 'number'), optional('publicada', 'Agenda publicada', 'select', yesNo), optional('inscripcionAbierta', 'Inscripción abierta', 'select', yesNo)];
export default function AgendaWorkspace({
  sessionKey,
  onEdit,
  onDelete,
  refresh,
  initialFilters = {}
}) {
  const {
    canManageEvent
  } = useAccess();
  const [draft, setDraft] = useState(initialFilters),
    [applied, setApplied] = useState(initialFilters),
    [dateMode, setDateMode] = useState('exact'),
    [timeMode, setTimeMode] = useState('range');
  const [agendas, setAgendas] = useState([]),
    [loading, setLoading] = useState(true),
    [error, setError] = useState(''),
    [filterError, setFilterError] = useState(''),
    [notice, setNotice] = useState('');
  const [page, setPage] = useState(0),
    [sort, setSort] = useState('date-desc');
  const [panel, setPanel] = useState(null),
    [panelAgenda, setPanelAgenda] = useState(null),
    [panelSessions, setPanelSessions] = useState([]),
    [panelLoading, setPanelLoading] = useState(false),
    [panelError, setPanelError] = useState(''),
    [panelFilters, setPanelFilters] = useState({}),
    [panelPage, setPanelPage] = useState(0);
  const panelSequence = useRef(0);
  const [target, setTarget] = useState(null),
    [action, setAction] = useState(''),
    [change, setChange] = useState({}),
    [busy, setBusy] = useState(false),
    [actionError, setActionError] = useState('');
  const modal = useRef(null),
    sequence = useRef(0);
  const api = (path, options) => request('agenda', path, {
    sessionKey,
    ...options
  });
  const load = useCallback(async () => {
    const seq = ++sequence.current;
    setLoading(true);
    setError('');
    try {
      const result = await request('agenda', `/api/agenda?${new URLSearchParams(applied)}`, {
        sessionKey
      });
      if (seq === sequence.current) setAgendas(Array.isArray(result) ? result : []);
    } catch (e) {
      if (seq === sequence.current) {
        setError(e.message);
        setAgendas([]);
      }
    } finally {
      if (seq === sequence.current) setLoading(false);
    }
  }, [applied, sessionKey]);
  useEffect(() => {
    let active = true;
    const invalidate = () => {
      sequence.current++;
    };
    Promise.resolve().then(() => {
      if (active) load();
    });
    return () => {
      active = false;
      invalidate();
    };
  }, [load, refresh]);
  const sessions = sessionRows(agendas, applied);
  let results = [...agendas];
  results.sort((a, b) => compareAgenda(a, b, sort));
  const pages = Math.max(1, Math.ceil(results.length / 15)),
    safePage = Math.min(page, pages - 1),
    visible = results.slice(safePage * 15, safePage * 15 + 15);
  function apply(e) {
    e.preventDefault();
    const values = cleanFilters(draft),
      message = validateFilters(values);
    setFilterError(message);
    if (message) return;
    setApplied(values);
    setPage(0);
    closePanel();
  }
  function removeFilter(keys) {
    setDraft(values => withoutFilters(values, keys));
    setApplied(values => withoutFilters(values, keys));
    setFilterError('');
    setPage(0);
    closePanel();
  }
  function clearFilters() {
    setDraft({});
    setApplied({});
    setFilterError('');
    setPage(0);
    setDateMode('exact');
    setTimeMode('range');
    closePanel();
  }
  function preset(days) {
    setDateMode(days ? 'range' : 'exact');
    setDraft(values => ({
      ...withoutFilters(values, ['fecha', 'fechaInicio', 'fechaFin']),
      ...datePreset(days)
    }));
    setFilterError('');
  }
  function closePanel() {
    setPanel(null);
    panelSequence.current++;
  }
  async function loadPanel(agenda, historico = false) {
    const seq = ++panelSequence.current;
    setPanelLoading(true);
    setPanelError('');
    setPanelSessions([]);
    try {
      const data = await api('/api/agenda/' + agenda.id + (historico ? '/sesiones/historial' : '/sesiones'));
      if (seq === panelSequence.current) setPanelSessions(Array.isArray(data) ? data : []);
    } catch (e) {
      if (seq === panelSequence.current) setPanelError(e.message);
    } finally {
      if (seq === panelSequence.current) setPanelLoading(false);
    }
  }
  function showSessions(agenda = null) {
    setPanelAgenda(agenda);
    setPanel('sessions');
    setPanelFilters({});
    setPanelPage(0);
    setPanelError('');
    if (agenda) loadPanel(agenda);else {
      panelSequence.current++;
      setPanelLoading(false);
    }
  }
  function showHistory(agenda) {
    if (!canManageEvent(agenda.eventoId)) return;
    setPanelAgenda(agenda);
    setPanel('history');
    loadPanel(agenda, true);
  }
  function showDetail(agenda) {
    setPanelAgenda(agenda);
    setPanel('detail');
  }
  const panelRows = (panelAgenda ? panelSessions : sessions).filter(row => matchesSession(row, panelFilters)).sort((a, b) => compareAgenda(a, b, 'date-desc'));
  const panelPages = Math.max(1, Math.ceil(panelRows.length / 8)),
    currentPanelPage = Math.min(panelPage, panelPages - 1);
  const currentAgenda = agendas.find(a => a.id === panelAgenda?.id) || panelAgenda;
  function begin(row, kind) {
    if (!canManageEvent(row.eventoId)) return;
    setTarget(row);
    setAction(kind);
    setActionError('');
    setChange({
      fecha: row.fecha,
      horaInicio: time(row.horaInicio),
      horaFin: time(row.horaFin),
      estadoDisponibilidad: row.estadoDisponibilidad,
      motivo: ''
    });
    modal.current.showModal();
  }
  async function submitSession(e) {
    e.preventDefault();
    setBusy(true);
    setActionError('');
    try {
      const path = `/api/agenda/${target.agendaId}/sesiones/${target.fechaOriginal}`;
      if (action === 'cancel') await api(path, {
        method: 'DELETE'
      });else {
        const errores = validarAgenda(change, target, true);
        if (Object.keys(errores).length) throw Error(Object.values(errores).join(' '));
        await api(path, {
          method: 'PUT',
          body: {
            ...change,
            revisionEsperada: target.revision ?? null
          }
        });
      }
      modal.current.close();
      setNotice(action === 'cancel' ? 'Sesión cancelada.' : 'Sesión reprogramada.');
      await load();
      if (panelAgenda) await loadPanel(panelAgenda);
    } catch (e) {
      setActionError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return <>
  <section className="card ei-filter-panel mb-4" aria-labelledby="agenda-filters-title"><div className="card-body">
   <FilterHeader titleId="agenda-filters-title" title="Encuentra agendas y sesiones" description="Empieza por el evento o el espacio. Añade fechas y condiciones sólo si las necesitas." applied={applied} />
   <form onSubmit={apply} aria-label="Buscar agendas y sesiones"><fieldset className="ei-filter-fieldset"><legend className="visually-hidden">Evento y espacio</legend><div className="row g-3"><Fields fields={basic.map(f => ({
                ...f,
                className: 'col-md-6',
                placeholder: f.name === 'nombreEvento' ? 'Ej. Jornada de tecnología' : 'Ej. Auditorio'
              }))} value={draft} onChange={setDraft} /></div></fieldset>
    <div className="row g-3 mt-1"><div className="col-lg-6"><div className="ei-filter-group"><div className="d-flex justify-content-between align-items-center gap-2 mb-2"><h3 className="h6 mb-0">Fecha de la sesión</h3><div className="ei-segment" role="group" aria-label="Tipo de filtro de fecha">{[['range', 'Rango'], ['exact', 'Un día']].map(([key, label]) => <button key={key} type="button" className={dateMode === key ? 'active' : ''} aria-pressed={dateMode === key} onClick={() => {
                      if (dateMode !== key) {
                        setDateMode(key);
                        setDraft(values => withoutFilters(values, ['fecha', 'fechaInicio', 'fechaFin']));
                      }
                    }}>{label}</button>)}</div></div><div className="row g-3"><Fields fields={dateMode === 'exact' ? [optional('fecha', 'Día', 'date')] : [optional('fechaInicio', 'Desde', 'date'), optional('fechaFin', 'Hasta', 'date')]} value={draft} onChange={setDraft} /></div></div></div>
    <div className="col-lg-6"><fieldset className="ei-filter-group"><legend className="h6 float-none w-auto">Estado de la programación</legend><div className="row g-3"><Fields fields={[optional('estadoDisponibilidad', 'Estado de agenda', 'select', states), optional('estadoSesion', 'Estado de sesión', 'select', states)]} value={draft} onChange={setDraft} /></div></fieldset></div></div>
    <div className="ei-quick-filters" role="group" aria-label="Elegir fechas rápidas"><span>Fechas rápidas</span><button type="button" onClick={() => preset(0)}>Hoy</button><button type="button" onClick={() => preset(6)}>Próximos 7 días</button><button type="button" onClick={() => {
              setDraft(values => withoutFilters(values, ['fecha', 'fechaInicio', 'fechaFin']));
              setFilterError('');
            }}>Cualquier fecha</button></div>
    <details className="ei-advanced mt-3"><summary>Más filtros <span className="fw-normal text-body-secondary">· horario, folios y publicación</span></summary><div className="ei-advanced-body">
     <fieldset className="ei-filter-group mb-3"><legend className="h6 float-none w-auto">Horario de la sesión</legend><div className="ei-segment mb-3 d-inline-flex" role="group" aria-label="Tipo de filtro de horario">{[['range', 'Intervalo'], ['exact', 'A una hora']].map(([key, label]) => <button key={key} type="button" className={timeMode === key ? 'active' : ''} aria-pressed={timeMode === key} onClick={() => {
                    if (timeMode !== key) {
                      setTimeMode(key);
                      setDraft(values => withoutFilters(values, ['hora', 'horaInicio', 'horaFin']));
                    }
                  }}>{label}</button>)}</div><div className="row g-3"><Fields fields={(timeMode === 'exact' ? [optional('hora', 'En curso a las', 'time')] : [optional('horaInicio', 'Desde', 'time'), optional('horaFin', 'Hasta', 'time')]).map(f => ({
                    ...f,
                    className: 'col-sm-6'
                  }))} value={draft} onChange={setDraft} /></div><p className="form-text mb-0">El intervalo encuentra sesiones que coincidan con parte del horario indicado.</p></fieldset>
     <fieldset className="ei-filter-fieldset"><legend className="h6">Folios y publicación</legend><div className="row g-3"><Fields fields={advanced} value={draft} onChange={setDraft} /></div></fieldset>
    </div></details>
    {filterError && <div className="alert alert-danger mt-3" role="alert">{filterError}</div>}
    <FilterActions draft={draft} applied={applied} loading={loading} onClear={clearFilters} label="Buscar agendas y sesiones" />
   </form>
  </div></section>
  <FilterChips applied={applied} onRemove={removeFilter} />
  {error && <div className="alert alert-danger" role="alert">{error}</div>}{notice && <div className="alert alert-success alert-dismissible" role="status">{notice}<button className="btn-close" aria-label="Cerrar aviso" onClick={() => setNotice('')} /></div>}
  <section aria-label="Resultados de agendas" className="ei-agendas-results">
   <div className="ei-results-header mb-3"><div><h2 className="h5 mb-1">Agendas <span className="badge ei-status">{loading || error ? '—' : agendas.length}</span></h2><span className="text-body-secondary">{loading ? 'Buscando sesiones…' : error ? 'Consulta no disponible' : `${sessions.length} sesiones coinciden con tu búsqueda`}</span></div><div className="ei-actions align-items-center"><button className="btn btn-outline-primary" disabled={loading || !!error || !sessions.length} onClick={() => showSessions()}>Ver sesiones de la búsqueda</button><label className="visually-hidden" htmlFor="agenda-sort">Ordenar agendas</label><select id="agenda-sort" className="form-select form-select-sm" value={sort} onChange={e => {
            setSort(e.target.value);
            setPage(0);
          }}><option value="date-desc">Fecha descendente</option><option value="date">Fecha ascendente</option></select><button className="btn btn-outline-secondary" disabled={loading} onClick={load}>Actualizar</button></div></div>
   {loading ? <div className="card ei-empty" role="status"><span className="spinner-border spinner-border-sm me-2" />Buscando agendas…</div> : error ? <div className="card ei-empty"><h3 className="h5">No se pudieron cargar las agendas</h3><button className="btn btn-outline-primary mt-2" onClick={load}>Reintentar consulta</button></div> : !results.length ? <div className="card ei-empty"><h3 className="h5">No se encontraron agendas</h3><p>Prueba con otras fechas o elimina alguno de los filtros.</p><button className="btn btn-outline-primary" onClick={clearFilters}>Mostrar todas las agendas</button></div> : <div className="ei-agenda-grid">{visible.map(agenda => <AgendaCard key={agenda.id} agenda={agenda} onSessions={showSessions} onDetail={showDetail} onHistory={showHistory} onEdit={onEdit} onDelete={onDelete} />)}</div>}
   <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mt-4"><span className="text-body-secondary" role="status">{loading ? 'Consultando…' : <>{results.length ? safePage * 15 + 1 : 0}–{Math.min((safePage + 1) * 15, results.length)} de {results.length} agendas</>}</span><div className="ei-actions align-items-center"><button className="btn btn-sm btn-outline-secondary" disabled={safePage === 0 || loading} onClick={() => setPage(safePage - 1)}>Anterior</button><span>Página {safePage + 1} de {pages}</span><button className="btn btn-sm btn-outline-secondary" disabled={safePage >= pages - 1 || loading} onClick={() => setPage(safePage + 1)}>Siguiente</button></div></div>
  </section>
  <Drawer open={panel !== null} onClose={closePanel} wide={panel === 'sessions'} title={panel === 'history' ? 'Historial de sesiones' : panel === 'detail' ? 'Detalle de agenda' : panelAgenda ? 'Sesiones de la agenda' : 'Sesiones de la búsqueda'} subtitle={panelAgenda ? <><EntityName type="eventoId" id={panelAgenda.eventoId} /> · Agenda #{panelAgenda.id}</> : 'Sesiones que coinciden con los filtros de la búsqueda'}>
   {panel === 'history' ? <>{panelLoading ? <p role='status'>Cargando historial…</p> : panelError ? <p className='alert alert-danger'>{panelError}</p> : <Result data={panelSessions} />}</> : panel === 'detail' ? <><AgendaSummary agenda={currentAgenda} />{canManageEvent(currentAgenda?.eventoId) && <button className="btn btn-primary mt-4" onClick={() => onEdit(currentAgenda)}>Editar agenda</button>}<button className="btn btn-outline-primary ms-2 mt-4" onClick={() => showSessions(currentAgenda)}>Ver sesiones</button></> : <>
    <div className="ei-context mb-3">{panelAgenda ? 'Aquí puedes consultar todas las sesiones de esta agenda y filtrar por fecha o estado.' : 'Estos resultados conservan los filtros de tu búsqueda de agendas.'}</div>
    <div className="card mb-3"><div className="card-body"><div className="row g-3"><Fields fields={[{
                ...optional('fecha', 'Fecha', 'date'),
                className: 'col-sm-6'
              }, {
                ...optional('estadoSesion', 'Estado de la sesión', 'select', states),
                className: 'col-sm-6'
              }]} value={panelFilters} onChange={value => {
                setPanelFilters(value);
                setPanelPage(0);
              }} /></div><button className="btn btn-sm btn-link mt-2 px-0" onClick={() => {
              setPanelFilters({});
              setPanelPage(0);
            }}>Limpiar filtros de sesiones</button></div></div>
    {panelError && <div className="alert alert-danger" role="alert">{panelError}<button className="btn btn-sm btn-outline-danger d-block mt-2" onClick={() => loadPanel(panelAgenda)}>Reintentar</button></div>}
    {panelLoading ? <div className="ei-empty" role="status"><span className="spinner-border spinner-border-sm me-2" />Cargando sesiones…</div> : !panelRows.length ? <div className="ei-empty">No hay sesiones para esta consulta.</div> : <><p className="text-body-secondary" role="status">{panelRows.length} sesiones encontradas</p><div className="ei-session-grid">{panelRows.slice(currentPanelPage * 8, currentPanelPage * 8 + 8).map(session => <SessionCard key={session.id} session={session} showEvent={!panelAgenda} onEdit={row => begin(row, 'edit')} onCancel={row => begin(row, 'cancel')} />)}</div><div className="ei-actions justify-content-between align-items-center mt-4"><button className="btn btn-outline-secondary" disabled={currentPanelPage === 0} onClick={() => setPanelPage(currentPanelPage - 1)}>Anterior</button><span>Página {currentPanelPage + 1} de {panelPages}</span><button className="btn btn-outline-secondary" disabled={currentPanelPage >= panelPages - 1} onClick={() => setPanelPage(currentPanelPage + 1)}>Siguiente</button></div></>}
   </>}
  </Drawer>
  <dialog ref={modal} className="ei-dialog" aria-labelledby="session-dialog-title" onCancel={e => {
      if (busy) e.preventDefault();
    }}><form onSubmit={submitSession}><div className="card-header d-flex justify-content-between align-items-center"><h2 className="h5 mb-0" id="session-dialog-title">{action === 'cancel' ? 'Cancelar' : 'Modificar'} sesión #{target?.id}</h2><button type="button" className="btn-close" aria-label="Cerrar" disabled={busy} onClick={() => modal.current.close()} /></div><div className="card-body"><p className="ei-context">Agenda #{target?.agendaId} · {date(target?.fecha)} · {time(target?.horaInicio)} – {time(target?.horaFin)}</p>{action === 'cancel' ? <p>La sesión dejará de estar disponible para sus participantes. ¿Quieres continuar?</p> : <div className="row g-3"><Fields fields={[field('fecha', 'Nueva fecha', 'date'), field('estadoDisponibilidad', 'Estado', 'select', true, states), field('horaInicio', 'Hora de inicio', 'time'), field('horaFin', 'Hora de cierre', 'time'), {
              ...field('motivo', 'Motivo del cambio', 'text', false),
              maxLength: 500,
              className: 'col-12'
            }]} value={change} onChange={value => { setChange(value); setActionError('') }} errors={validarAgenda(change, target)} /></div>}{actionError && <div className="alert alert-danger mt-3" role="alert">{actionError}</div>}</div><div className="card-footer ei-actions justify-content-end"><button className="btn btn-outline-secondary" type="button" disabled={busy} onClick={() => modal.current.close()}>Volver</button><button className={`btn ${action === 'cancel' ? 'btn-danger' : 'btn-primary'}`} disabled={busy || action !== 'cancel' && Object.keys(validarAgenda(change, target)).length > 0}>{busy ? 'Guardando…' : action === 'cancel' ? 'Confirmar cancelación' : 'Guardar cambios'}</button></div></form></dialog>
 </>;
}
function AgendaSummary({
  agenda
}) {
  const summary = {
    ...agenda
  };
  delete summary.sesiones;
  return <div className="p-2"><h3 className="h6 mb-3">Información de la agenda #{agenda.id}</h3><Result data={summary} /></div>;
}
