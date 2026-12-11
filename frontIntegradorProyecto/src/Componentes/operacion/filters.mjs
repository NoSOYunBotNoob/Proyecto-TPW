import { cleanFilters, format, title } from './presentation.mjs';
export function sameFilters(a, b) {
  const left = cleanFilters(a),
    right = cleanFilters(b);
  return Object.keys(left).length === Object.keys(right).length && Object.entries(left).every(([k, v]) => String(v) === String(right[k]));
}
export function filterConditions(values) {
  const filters = cleanFilters(values),
    conditions = [];
  const grouped = new Set(['fechaInicio', 'fechaFin', 'horaInicio', 'horaFin']);
  for (const [key, value] of Object.entries(filters)) {
    if (grouped.has(key)) continue;
    const label = {
      eventoId: 'Evento · folio',
      agendaId: 'Agenda · folio',
      estudianteId: 'Estudiante · folio',
      espacioId: 'Espacio · folio',
      estadoDisponibilidad: 'Estado de agenda'
    }[key] || title(key);
    const display = ['publicada', 'inscripcionAbierta'].includes(key) ? String(value) === 'true' ? 'Sí' : 'No' : format(key === 'estadoSesion' ? 'estado' : key, value);
    conditions.push({
      key,
      keys: [key],
      label,
      value: display
    });
  }
  if (filters.fechaInicio || filters.fechaFin) conditions.push({
    key: 'dates',
    keys: ['fechaInicio', 'fechaFin'],
    label: 'Fechas',
    value: filters.fechaInicio && filters.fechaFin ? `${format('fecha', filters.fechaInicio)} – ${format('fecha', filters.fechaFin)}` : filters.fechaInicio ? `Desde ${format('fecha', filters.fechaInicio)}` : `Hasta ${format('fecha', filters.fechaFin)}`
  });
  if (filters.horaInicio || filters.horaFin) conditions.push({
    key: 'hours',
    keys: ['horaInicio', 'horaFin'],
    label: 'Horario',
    value: `${format('horaInicio', filters.horaInicio)} – ${format('horaFin', filters.horaFin)}`
  });
  return conditions;
}
export function withoutFilters(values, keys) {
  return Object.fromEntries(Object.entries(values).filter(([key]) => !keys.includes(key)));
}

// Usa el calendario local; convertir a UTC puede cambiar el día elegido.
export function datePreset(days = 0, now = new Date()) {
  const local = value => `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`;
  const end = new Date(now.getFullYear(), now.getMonth(), now.getDate() + days);
  return days ? {
    fechaInicio: local(now),
    fechaFin: local(end)
  } : {
    fecha: local(now)
  };
}
