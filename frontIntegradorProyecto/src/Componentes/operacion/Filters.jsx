import { useId } from 'react';
import { Fields } from './Forms';
import { EntityName } from './Names.jsx';
import { filterConditions, sameFilters } from './filters.mjs';
import { isNamedRelation } from './resolverNombres.mjs';
export function FilterChips({
  applied,
  onRemove
}) {
  const conditions = filterConditions(applied);
  if (!conditions.length) return null;
  return <div className="ei-applied" aria-label="Filtros aplicados"><span className="ei-applied-label">Tu búsqueda</span><div className="ei-actions">{conditions.map(condition => <button type="button" className="ei-filter-chip" key={condition.key} onClick={() => onRemove(condition.keys)} aria-label={`Quitar ${condition.label}: ${condition.value}`}><span>{condition.label}: <strong>{condition.value}</strong></span><span aria-hidden="true">×</span></button>)}</div></div>;
}
export function FilterHeader({
  title = 'Encuentra lo que necesitas',
  description,
  applied,
  titleId
}) {
  const count = filterConditions(applied).length;
  return <div className="ei-results-header align-items-start mb-4"><div><p className="ei-eyebrow mb-1">Búsqueda</p><h2 id={titleId} className="h5 mb-2">{title}</h2><p className="text-body-secondary mb-0">{description}</p></div><span className="badge ei-status">{count ? `${count} ${count === 1 ? 'filtro activo' : 'filtros activos'}` : 'Sin filtros'}</span></div>;
}
export function FilterActions({
  draft,
  applied,
  loading,
  onClear,
  label = 'Buscar registros'
}) {
  const changed = !sameFilters(draft, applied);
  return <div className="ei-filter-actions"><div className="ei-actions"><button className="btn btn-primary" disabled={loading}>{loading ? 'Buscando…' : label}</button><button className="btn btn-outline-secondary" type="button" onClick={onClear}>Limpiar filtros</button></div><span className={`form-text m-0 ${changed ? 'ei-pending' : ''}`} role="status">{changed ? 'Hay cambios sin aplicar. Pulsa Buscar.' : 'Los filtros se combinan entre sí.'}</span></div>;
}
export function RecordFilters({
  service,
  schema,
  draft,
  applied,
  onChange,
  onApply,
  onClear,
  onRemove,
  loading
}) {
  const id = useId();
  const primary = service === 'qr' ? ['eventoId', 'fechaEvento'] : ['eventoId', 'estado'];
  const prepare = field => ({
    ...field,
    placeholder: field.type === 'select' ? 'Cualquiera' : undefined,
    label: field.type === 'number' ? `Folio ${field.name === 'estudianteId' ? 'del estudiante' : field.name === 'agendaId' ? 'de la agenda' : 'del evento'}` : field.label,
    className: 'col-md-6',
    help: field.type === 'number' ? 'Introduce el folio del registro existente.' : undefined
  });
  return <><section className="card ei-filter-panel mb-3"><div className="card-body">
  <FilterHeader title={service === 'qr' ? 'Busca códigos por evento o sesión' : 'Encuentra las inscripciones'} description="Completa sólo lo que necesites. Los campos vacíos incluyen todas las opciones." applied={applied} />
  <form onSubmit={onApply} aria-label={`Buscar ${schema.title.toLowerCase()}`}>
   <fieldset className="ei-filter-fieldset"><legend className="visually-hidden">Filtros principales</legend><div className="row g-3"><Fields fields={schema.filters.filter(f => primary.includes(f.name)).map(prepare)} value={draft} onChange={onChange} /></div></fieldset>
   <details className="ei-advanced mt-3"><summary>Más filtros <span className="fw-normal text-body-secondary">· {service === 'qr' ? 'agenda' : 'agenda y estudiante'}</span></summary><div className="ei-advanced-body"><div className="row g-3"><Fields fields={schema.filters.filter(f => !primary.includes(f.name)).map(prepare)} value={draft} onChange={onChange} /></div></div></details>
   {Object.entries(draft).some(([k, v]) => isNamedRelation(k) && Number(v) > 0) && <div className="ei-relation-preview" id={id}>{Object.entries(draft).filter(([k, v]) => isNamedRelation(k) && Number(v) > 0).map(([key, value]) => <div key={key}><span className="text-body-secondary">{key === 'estudianteId' ? 'Estudiante' : 'Evento'} #{value}: </span><EntityName type={key} id={Number(value)} /></div>)}</div>}
   <FilterActions draft={draft} applied={applied} loading={loading} onClear={onClear} />
  </form>
 </div></section><FilterChips applied={applied} onRemove={onRemove} /></>;
}
