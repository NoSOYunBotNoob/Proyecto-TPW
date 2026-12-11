export const titles = {
  id: 'Folio',
  agendaId: 'Agenda',
  eventoId: 'Evento',
  espacioId: 'Espacio',
  estudianteId: 'Estudiante',
  estudianteNombre: 'Estudiante',
  fecha: 'Fecha',
  fechaOriginal: 'Fecha original',
  fechaInicio: 'Desde',
  fechaFin: 'Hasta',
  fechaEvento: 'Fecha de la sesión',
  fechaInicioEfectiva: 'Primera sesión vigente',
  fechaFinEfectiva: 'Última sesión vigente',
  horaInicio: 'Inicio',
  horaFin: 'Fin',
  estadoDisponibilidad: 'Estado',
  estado: 'Estado',
  publicada: 'Publicación',
  inscripcionInicio: 'Apertura de inscripción',
  inscripcionFin: 'Cierre de inscripción',
  inscripcionAbierta: 'Inscripción',
  fechaInscripcion: 'Fecha de inscripción',
  posicionEspera: 'Lugar en lista de espera',
  modificada: 'Reprogramada',
  fechaGeneracion: 'Generado el',
  fechaExpiracion: 'Válido hasta',
  sesiones: 'Sesiones',
  estadoSesion: 'Estado de la sesión',
  nombreEvento: 'Nombre del evento',
  nombreEspacio: 'Nombre del espacio',
  hora: 'En curso a las',
  disponible: 'Disponibilidad',
  mensaje: 'Mensaje',
  message: 'Mensaje',
  token: 'Token de acceso QR',
  codigoQr: 'Código QR',
  asistenciaId: 'Asistencia',
  inscripcionId: 'Inscripción',
  sesionId: 'Sesión',
  fechaHoraEntrada: 'Entrada registrada',
  asistio: 'Asistencia confirmada',
  registradaAhora: 'Nuevo registro',
  latitud: 'Latitud',
  longitud: 'Longitud',
  completada: 'Completada',
  motivo: 'Motivo',
  revision: 'Versión'
};
export function title(key) {
  return titles[key] || key.replace(/([a-záéíóú])([A-Z])/g, '$1 $2').replace(/_/g, ' ').replace(/^./, c => c.toUpperCase());
}
export function readable(value) {
  return value === 'EN_LISTA_ESPERA' ? 'En lista de espera' : String(value).toLocaleLowerCase('es-MX').replace(/_/g, ' ').replace(/^./, c => c.toUpperCase());
}
export function date(value) {
  if (!value) return '—';
  const match = String(value).match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!match) return String(value);
  return new Intl.DateTimeFormat('es-MX', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  }).format(new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]), 12));
}
export function time(value) {
  return value ? String(value).slice(0, 5) : '—';
}
export function format(key, value) {
  if (value === null || value === undefined || value === '') return '—';
  if (typeof value === 'boolean') {
    if (key === 'publicada') return value ? 'Publicada' : 'Borrador';
    if (key === 'disponible') return value ? 'Disponible' : 'No disponible';
    if (key === 'modificada') return value ? 'Sí' : 'Sin cambios';
    return value ? 'Sí' : 'No';
  }
  if (key.startsWith('hora')) return time(value);
  if (key.startsWith('fecha') || key === 'inscripcionInicio' || key === 'inscripcionFin') return date(value) + (String(value).includes('T') ? ` · ${time(String(value).split('T')[1])}` : '');
  if (key === 'estado' || key === 'estadoDisponibilidad') return readable(value);
  if (['id', 'eventoId', 'agendaId', 'espacioId', 'estudianteId', 'sesionId', 'asistenciaId', 'inscripcionId'].includes(key)) return `#${value}`;
  return String(value);
}
export function cleanFilters(values) {
  return Object.fromEntries(Object.entries(values).filter(([, v]) => v !== '' && v !== null && v !== undefined).map(([k, v]) => [k, typeof v === 'string' ? v.trim() : v]).filter(([, v]) => v !== ''));
}
export function validateFilters(values) {
  if (values.fechaInicio && values.fechaFin && values.fechaFin < values.fechaInicio) return 'La fecha final debe ser igual o posterior a la inicial.';
  if (Boolean(values.horaInicio) !== Boolean(values.horaFin)) return 'Completa las dos horas para consultar un intervalo.';
  if (values.horaInicio && values.horaFin <= values.horaInicio) return 'La hora final debe ser posterior a la inicial.';
  return '';
}
export function matchesSession(s, f) {
  const from = f.fecha || f.fechaInicio,
    to = f.fecha || f.fechaFin;
  return (!from || s.fecha >= from) && (!to || s.fecha <= to) && (!f.estadoSesion || s.estadoDisponibilidad === f.estadoSesion) && (!f.hora || time(s.horaInicio) <= time(f.hora) && time(s.horaFin) > time(f.hora)) && (!f.horaInicio || time(s.horaInicio) < time(f.horaFin) && time(s.horaFin) > time(f.horaInicio));
}
export function sessionRows(agendas, filters) {
  return agendas.flatMap(a => (a.sesiones || []).filter(s => matchesSession(s, filters)).map(s => ({
    ...s,
    agendaId: s.agendaId ?? a.id,
    eventoId: s.eventoId ?? a.eventoId,
    espacioId: s.espacioId ?? a.espacioId
  }))).sort((a, b) => `${a.fecha} ${a.horaInicio}`.localeCompare(`${b.fecha} ${b.horaInicio}`) || a.id - b.id);
}
