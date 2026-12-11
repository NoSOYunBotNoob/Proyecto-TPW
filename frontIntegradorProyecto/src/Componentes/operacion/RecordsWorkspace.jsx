import { useAccess } from './accessContext';
import { sortInscriptionDates, sortQrDates } from './sorting.mjs';
import AgendaSchedule from './AgendaSchedule.jsx';
import { useEffect, useRef, useState, useMemo } from 'react';
import { request } from './api';
import { schemas } from './schemas';
import { Value } from './Results';
import { RecordFilters } from './Filters.jsx';
import { cleanFilters } from './presentation.mjs';
import { withoutFilters } from './filters.mjs';
function RecordIdentity({
  row,
  service
}) {
  if (service === 'inscripciones') return <><strong className="d-block mt-1"><Value name="eventoId" value={row.eventoId} /></strong><AgendaSchedule id={row.agendaId} /></>;
  return <strong className="d-block mt-1"><Value name="eventoId" value={row.eventoId} /></strong>;
}
function RecordActions({
  row,
  service,
  onDetail,
  onImage,
  disabled
}) {
  return <div className="ei-actions"><button className="btn btn-sm btn-outline-primary" disabled={disabled} onClick={() => onDetail(row)}>Ver detalle<span className="visually-hidden">{service === 'qr' ? ' del evento' : ' de la inscripción'}</span></button>{service === 'qr' && <button className="btn btn-sm btn-primary" disabled={disabled} onClick={() => onImage(row)}>Ver QR</button>}</div>;
}
function Status({
  row
}) {
  return <><Value name="estado" value={row.estado} />{row.estado === 'EN_LISTA_ESPERA' && row.posicionEspera != null && <span className="ei-secondary-line">Lugar {row.posicionEspera} en espera</span>}</>;
}
export default function RecordsWorkspace({
  service,
  sessionKey,
  refresh,
  onDetail,
  onImage,
  onCreate,
  initialFilters = {}
}) {
  const {
    staff
  } = useAccess();
  const schema = schemas[service],
    sequence = useRef(0);
  const [dateOrder, setDateOrder] = useState('desc');
  const [draft, setDraft] = useState(initialFilters),
    [applied, setApplied] = useState(initialFilters),
    [records, setRows] = useState([]),
    [page, setPage] = useState(0),
    [size, setSize] = useState(20),
    [loading, setLoading] = useState(true),
    [error, setError] = useState(''),
    [view, setView] = useState('table'),
    [reload, setReload] = useState(0);
  useEffect(() => {
    const seq = ++sequence.current;
    let active = true;
    const invalidate = () => {
      sequence.current++;
    };
    const query = new URLSearchParams(applied);
    Promise.resolve().then(() => {
      if (!active) return;
      setLoading(true);
      setError('');
      return request(service, `${schema.path}?${query}`, {
        sessionKey
      }).then(data => {
        if (seq === sequence.current) setRows(Array.isArray(data) ? data : []);
      }).catch(e => {
        if (seq === sequence.current) {
          setError(e.message);
          setRows([]);
        }
      }).finally(() => {
        if (seq === sequence.current) setLoading(false);
      });
    });
    return () => {
      active = false;
      invalidate();
    };
  }, [service, sessionKey, applied, refresh, reload, schema.path]);
  function clear() {
    setDraft({});
    setApplied({});
    setPage(0);
  }
  function remove(keys) {
    setDraft(values => withoutFilters(values, keys));
    setApplied(values => withoutFilters(values, keys));
    setPage(0);
  }
  const isQr = service === 'qr',
    hasFilters = Object.keys(applied).length > 0;
  const ordered = useMemo(() => isQr ? sortQrDates(records, dateOrder) : sortInscriptionDates(records, dateOrder), [isQr, records, dateOrder]);
  const currentPage = Math.min(page, Math.max(0, Math.ceil(ordered.length / size) - 1));
  const rows = ordered.slice(currentPage * size, (currentPage + 1) * size);
  const stats = isQr ? [['Códigos en esta página', rows.length], ['Sesiones en esta página', new Set(rows.map(row => `${row.agendaId}:${row.fechaEvento}`)).size]] : [['Inscripciones en esta página', rows.length], ['Inscritos en esta página', rows.filter(row => row.estado === 'INSCRITO').length], ['En espera en esta página', rows.filter(row => row.estado === 'EN_LISTA_ESPERA').length]];
  return <>
  <RecordFilters service={service} schema={schema} draft={draft} applied={applied} onChange={setDraft} onApply={e => {
      e.preventDefault();
      setApplied(cleanFilters(draft));
      setPage(0);
    }} onClear={clear} onRemove={remove} loading={loading} />
  <div className="ei-summary-strip mb-4" aria-label="Resumen de la página">{stats.map(([label, value]) => <div key={label}><strong>{loading ? '—' : value}</strong><span>{label}</span></div>)}</div>
  <section className="card ei-records" aria-labelledby="records-heading" aria-busy={loading}>
   <header className="card-header ei-results-header"><div><h2 className="h5 mb-1" id="records-heading">{hasFilters ? 'Resultados de tu búsqueda' : isQr ? 'Códigos de acceso' : 'Participantes e inscripciones'}</h2><p className="text-body-secondary small mb-0">{loading ? 'Consultando registros…' : `${rows.length} registros en esta página · ${staff ? 'abre un detalle para editar o eliminar' : 'consulta el detalle de tus inscripciones'}.`}</p></div><div className="ei-actions align-items-center"><label className="ei-page-size">{isQr ? 'Ordenar por fecha de sesión' : 'Ordenar por fecha'}<select className="form-select form-select-sm" style={{
              width: 'auto'
            }} aria-label={isQr ? 'Ordenar códigos QR por fecha de sesión' : 'Ordenar inscripciones por fecha'} value={dateOrder} onChange={e => {
              setDateOrder(e.target.value);
              setPage(0);
            }}><option value="desc">Fecha descendente</option><option value="asc">Fecha ascendente</option></select></label><div className="ei-segment ei-record-view" role="group" aria-label="Presentación de resultados">{[['table', 'Tabla'], ['cards', 'Tarjetas']].map(([key, label]) => <button type="button" key={key} className={view === key ? 'active' : ''} aria-pressed={view === key} onClick={() => setView(key)}>{label}</button>)}</div><button className="btn btn-sm btn-outline-secondary" disabled={loading} onClick={() => setReload(v => v + 1)}>Actualizar</button></div></header>
   {loading ? <div className="ei-empty" role="status"><span className="spinner-border spinner-border-sm me-2" />Buscando {isQr ? 'códigos QR' : 'inscripciones'}…</div> : error ? <div className="ei-empty" role="alert"><h3 className="h5">No se pudieron cargar los registros</h3><p>{error}</p><button className="btn btn-outline-primary" onClick={() => setReload(v => v + 1)}>Reintentar</button></div> : !rows.length ? <div className="ei-empty"><div className="ei-empty-mark" aria-hidden="true">⌕</div><h3 className="h5">{page > 0 ? 'No hay más registros' : hasFilters ? 'No encontramos coincidencias' : 'Todavía no hay registros'}</h3><p>{page > 0 ? 'Regresa a la página anterior para continuar.' : hasFilters ? 'Prueba quitando un filtro o cambiando los datos de búsqueda.' : `Crea ${isQr ? 'un código QR para una sesión' : 'la primera inscripción'} para comenzar.`}</p>{(page > 0 || hasFilters || onCreate) && <button className="btn btn-outline-primary" onClick={page > 0 ? () => setPage(p => p - 1) : hasFilters ? clear : onCreate}>{page > 0 ? 'Volver a la página anterior' : hasFilters ? 'Mostrar todos los registros' : `Crear ${schema.singular}`}</button>}</div> : <>
    <div className={`ei-record-table ${view === 'cards' ? 'd-none' : ''}`}><div className="table-responsive" tabIndex={0} role="region" aria-label={`Tabla de ${schema.title.toLowerCase()}`}><table className="table table-hover mb-0"><caption className="visually-hidden">{schema.title}. Página {currentPage + 1}. Los detalles incluyen las acciones de edición y eliminación.</caption><thead><tr><th scope="col">{isQr ? 'Evento' : 'Evento y horario'}</th><th scope="col">{isQr ? 'Fecha de la sesión' : 'Estudiante'}</th><th scope="col">{isQr ? 'Válido hasta' : 'Estado'}</th>{!isQr && <th scope="col">Fecha de inscripción</th>}<th scope="col">Acciones</th></tr></thead><tbody>{rows.map(row => <tr key={row.id}><td><RecordIdentity row={row} service={service} /></td><td>{isQr ? <Value name="fechaEvento" value={row.fechaEvento} /> : row.estudianteNombre || <Value name="estudianteId" value={row.estudianteId} />}</td><td>{isQr ? <Value name="fechaExpiracion" value={row.fechaExpiracion} /> : <Status row={row} />}</td>{!isQr && <td><Value name="fechaInscripcion" value={row.fechaInscripcion} /></td>}<td><RecordActions {...{
                      row,
                      service,
                      onDetail,
                      onImage
                    }} /></td></tr>)}</tbody></table></div></div>
    <div className={`ei-record-cards ${view === 'cards' ? 'ei-cards-selected' : ''}`}>{rows.map(row => <article className="ei-record-card" key={row.id}><header><RecordIdentity row={row} service={service} /></header><dl className="ei-card-facts mt-3"><div><dt>{isQr ? 'Fecha de la sesión' : 'Estudiante'}</dt><dd>{isQr ? <Value name="fechaEvento" value={row.fechaEvento} /> : row.estudianteNombre || <Value name="estudianteId" value={row.estudianteId} />}</dd></div><div><dt>{isQr ? 'Válido hasta' : 'Estado'}</dt><dd>{isQr ? <Value name="fechaExpiracion" value={row.fechaExpiracion} /> : <Status row={row} />}</dd></div></dl><footer className="mt-3"><RecordActions {...{
                row,
                service,
                onDetail,
                onImage
              }} /></footer></article>)}</div>
   </>}
   <footer className="card-footer ei-pagination"><label className="ei-page-size">Mostrar<select aria-label="Registros por página" className="form-select form-select-sm" value={size} disabled={loading} onChange={e => {
            setSize(Number(e.target.value));
            setPage(0);
          }}>{[10, 20, 50].map(n => <option key={n} value={n}>{n}</option>)}</select>por página</label><div className="ei-actions align-items-center"><button className="btn btn-sm btn-outline-secondary" disabled={!currentPage || loading} onClick={() => setPage(currentPage - 1)}>Anterior</button><span role="status">Página {currentPage + 1}</span><button className="btn btn-sm btn-outline-secondary" disabled={loading || !!error || (currentPage + 1) * size >= ordered.length} onClick={() => setPage(currentPage + 1)}>Siguiente</button></div></footer>
  </section>
 </>;
}
