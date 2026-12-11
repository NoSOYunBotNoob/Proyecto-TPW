const field = (name, label, type = 'text', required = true, options) => ({
  name,
  label,
  type,
  required,
  options
});
export const states = ['RESERVADO', 'CANCELADO', 'BLOQUEADO', 'POSPUESTO'];
export const schemas = {
  agenda: {
    title: 'Agenda',
    subtitle: 'Organiza los espacios, horarios y sesiones de tus eventos.',
    singular: 'agenda',
    path: '/api/agenda',
    fields: [
      field('eventoId', 'Evento', 'number'),
      field('fechaInicio', 'Fecha de inicio', 'date'),
      field('fechaFin', 'Fecha de cierre', 'date'),
      field('horaInicio', 'Hora de inicio', 'time'),
      field('horaFin', 'Hora de cierre', 'time'),
      field('estadoDisponibilidad', 'Disponibilidad', 'select', true, states),
      field('publicada', 'Publicada', 'checkbox', true),
      field('inscripcionInicio', 'Apertura de inscripción', 'datetime-local', true),
      field('inscripcionFin', 'Cierre de inscripción', 'datetime-local', true),
    ],
    filters: [field('eventoId', 'Evento', 'number', false), field('espacioId', 'Espacio', 'number', false), field('fecha', 'Fecha', 'date', false), field('nombreEvento', 'Nombre del evento', 'text', false), field('estadoDisponibilidad', 'Estado', 'select', false, states)],
    columns: ['id', 'eventoId', 'espacioId', 'fechaInicio', 'fechaFin', 'horaInicio', 'estadoDisponibilidad', 'publicada']
  },
  inscripciones: {
    title: 'Inscripciones',
    subtitle: 'Gestiona participantes, reservas y listas de espera.',
    singular: 'inscripción',
    path: '/api/inscripciones',
    fields: [field('eventoId', 'Evento', 'number'), field('agendaId', 'ID de la agenda', 'number'), field('estudianteId', 'ID del estudiante', 'number')],
    filters: [field('eventoId', 'Evento', 'number', false), field('agendaId', 'Agenda', 'number', false), field('estudianteId', 'Estudiante', 'number', false), field('estado', 'Estado', 'select', false, ['INSCRITO', 'CANCELADO', 'EN_LISTA_ESPERA'])],
    columns: ['id', 'eventoId', 'agendaId', 'estudianteId', 'fechaInscripcion', 'estado', 'posicionEspera']
  },
  qr: {
    title: 'Códigos QR',
    subtitle: 'Genera accesos por sesión y registra la asistencia.',
    singular: 'código QR',
    path: '/api/qr',
    fields: [field('eventoId', 'Evento', 'number'), field('agendaId', 'ID de la agenda', 'number'), field('fechaEvento', 'Fecha de la sesión', 'date')],
    filters: [field('eventoId', 'Evento', 'number', false), field('agendaId', 'Agenda', 'number', false), field('fechaEvento', 'Fecha', 'date', false)],
    columns: ['id', 'eventoId', 'agendaId', 'fechaEvento', 'fechaGeneracion', 'fechaExpiracion']
  }
};
export const labels = {
  id: 'Folio',
  eventoId: 'Evento',
  espacioId: 'Espacio',
  agendaId: 'Agenda',
  estudianteId: 'Estudiante',
  fechaInicio: 'Inicio',
  fechaFin: 'Cierre',
  horaInicio: 'Horario',
  estadoDisponibilidad: 'Estado',
  publicada: 'Publicada',
  fechaInscripcion: 'Inscripción',
  estado: 'Estado',
  posicionEspera: 'Posición',
  fechaEvento: 'Sesión',
  fechaGeneracion: 'Generación',
  fechaExpiracion: 'Expiración'
};
export { field };
