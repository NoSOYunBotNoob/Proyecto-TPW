import { Value } from './Results';
import { EntityName } from './Names.jsx';
import { useAccess } from './accessContext';
import { date, time } from './presentation.mjs';
export function AgendaCard({
  agenda,
  onSessions,
  onDetail,
  onEdit,
  onDelete,
  onHistory
}) {
  const {
    canManageEvent
  } = useAccess();
  const staff = canManageEvent(agenda.eventoId);
  return <article className="card ei-agenda-card"><div className="card-body">
  <div className="d-flex justify-content-between gap-2 align-items-start mb-3"><span className="ei-eyebrow">Agenda #{agenda.id}</span><Value name="estadoDisponibilidad" value={agenda.estadoDisponibilidad} /></div>
  <h3 className="h5 mb-2"><EntityName type="eventoId" id={agenda.eventoId} /></h3>
  <p className="text-body-secondary mb-4"><EntityName type="espacioId" id={agenda.espacioId} /></p>
  <dl className="ei-card-facts"><div><dt>Periodo de sesiones</dt><dd>{date(agenda.fechaInicioEfectiva || agenda.fechaInicio)}<span className="d-block">al {date(agenda.fechaFinEfectiva || agenda.fechaFin)}</span></dd></div><div><dt>Horario base</dt><dd>{time(agenda.horaInicio)} – {time(agenda.horaFin)}</dd></div><div><dt>Publicación</dt><dd>{agenda.publicada ? 'Publicada' : 'Borrador'}</dd></div><div><dt>Sesiones programadas</dt><dd>{agenda.sesiones?.length ?? 0}</dd></div></dl>
 </div><footer className="card-footer"><button className="btn btn-primary w-100 mb-2" onClick={() => onSessions(agenda)}>Ver sesiones</button><div className="ei-actions"><button className="btn btn-sm btn-outline-secondary" onClick={() => onDetail(agenda)}>Detalle</button>{staff && <>{onHistory && <button className="btn btn-sm btn-outline-secondary" onClick={() => onHistory(agenda)}>Historial</button>}<button className="btn btn-sm btn-outline-primary" onClick={() => onEdit(agenda)}>Editar</button><button className="btn btn-sm btn-outline-danger ms-auto" onClick={() => onDelete(agenda)}>Eliminar</button></>}</div></footer></article>;
}
export function SessionCard({
  session,
  onEdit,
  onCancel,
  showEvent = false
}) {
  const {
    canManageEvent
  } = useAccess();
  const staff = canManageEvent(session.eventoId);
  return <article className="card ei-session-card"><div className="card-body"><div className="d-flex justify-content-between gap-2 mb-3"><span className="ei-eyebrow">Sesión #{session.id}</span><Value name="estadoDisponibilidad" value={session.estadoDisponibilidad} /></div>
  <h3 className="h5 mb-1">{date(session.fecha)}</h3><p className="ei-session-time">{time(session.horaInicio)} – {time(session.horaFin)}</p>
  {showEvent && <p className="fw-semibold mb-1"><EntityName type="eventoId" id={session.eventoId} /></p>}
  <p className="text-body-secondary mb-2"><EntityName type="espacioId" id={session.espacioId} /></p>
  <p className="form-text mb-0">{session.modificada ? `Modificada · fecha original: ${date(session.fechaOriginal)}` : 'Conserva su programación original'}</p>
 </div>{staff && <footer className="card-footer ei-actions"><button className="btn btn-sm btn-outline-primary" onClick={() => onEdit(session)}>Modificar sesión</button><button className="btn btn-sm btn-outline-danger" disabled={session.estadoDisponibilidad === 'CANCELADO'} onClick={() => onCancel(session)}>Cancelar sesión</button></footer>}</article>;
}
