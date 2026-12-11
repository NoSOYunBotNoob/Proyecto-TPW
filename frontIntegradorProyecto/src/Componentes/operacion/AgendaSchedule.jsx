import { useEffect, useState } from 'react';
import { useAgendaSchedule } from './namesContext';
import { format } from './presentation.mjs';
function scheduleText(agenda) {
  if (!agenda?.horaInicio || !agenda?.horaFin) return 'Horario no disponible';
  const hours = `${format('horaInicio', agenda.horaInicio)} a ${format('horaFin', agenda.horaFin)}`;
  if (!agenda.fechaInicio) return hours;
  const dates = agenda.fechaInicio === agenda.fechaFin || !agenda.fechaFin ? format('fechaInicio', agenda.fechaInicio) : `${format('fechaInicio', agenda.fechaInicio)} al ${format('fechaFin', agenda.fechaFin)}`;
  return `${dates} · ${hours}`;
}
export default function AgendaSchedule({
  id
}) {
  const resolve = useAgendaSchedule(),
    [entry, setEntry] = useState(null);
  useEffect(() => {
    let active = true;
    if (resolve && id) resolve(id).then(result => {
      if (active) setEntry({
        resolve,
        id,
        ...result
      });
    });
    return () => {
      active = false;
    };
  }, [resolve, id]);
  const current = entry?.resolve === resolve && String(entry.id) === String(id) ? entry : null;
  return <span title={current?.error} className="ei-secondary-line">{!id ? 'Sin agenda asignada' : current ? scheduleText(current.agenda) : resolve ? 'Cargando horario…' : 'Horario no disponible'}</span>;
}
