export function compareAgenda(a, b, order = 'date-desc') {
  const descending = order.endsWith('-desc'),
    folio = order.startsWith('folio');
  if (folio) return (Number(a.id) - Number(b.id)) * (descending ? -1 : 1);
  const date = row => row.fecha || row.fechaInicioEfectiva || row.fechaInicio;
  const left = date(a),
    right = date(b);
  // Las fechas ausentes permanecen al final en ambas direcciones.
  if (!left || !right) return left ? -1 : right ? 1 : Number(a.id) - Number(b.id);
  const result = String(left).localeCompare(String(right)) || String(a.horaInicio || '').localeCompare(String(b.horaInicio || '')) || Number(a.id) - Number(b.id);
  return result * (descending ? -1 : 1);
}
export const sortInscriptionDates = (rows, direction = 'desc') => sortRecordDates(rows, direction, 'fechaInscripcion');
export const sortQrDates = (rows, direction = 'desc') => sortRecordDates(rows, direction, 'fechaEvento');
function sortRecordDates(rows, direction, field) {
  const factor = direction === 'desc' ? -1 : 1;
  return [...rows].sort((a, b) => {
    const left = a[field],
      right = b[field];
    if (!left || !right) return left ? -1 : right ? 1 : (Number(a.id) - Number(b.id)) * factor;
    return (String(left).localeCompare(String(right)) || Number(a.id) - Number(b.id)) * factor;
  });
}
