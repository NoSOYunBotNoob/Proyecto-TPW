import { useState } from 'react';
import { field } from './schemas';
import { Fields } from './Forms';
import Result from './Results';
import Scan from './QrScan';
import { useAccess } from './accessContext';
import { validarAgenda } from './validacionAgenda';
export function ActionForm({
  title,
  description,
  fields,
  button = 'Consultar',
  run
}) {
  const {
      ownStudentId,
      staff
    } = useAccess(),
    own = staff ? '' : ownStudentId;
  const [value, setValue] = useState({
      estudianteId: own
    }),
    [busy, setBusy] = useState(false),
    [result, setResult] = useState(null),
    [error, setError] = useState('');
  const erroresHorario = fields.some(f => f.name === 'horaInicio') ? validarAgenda(value) : {};
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    setResult(null);
    try {
      if (Object.keys(erroresHorario).length) throw Error(Object.values(erroresHorario).join(' '));
      const submitted = own ? {
        ...value,
        estudianteId: own
      } : value;
      const body = Object.fromEntries(fields.filter(f => submitted[f.name] !== '' && submitted[f.name] != null).map(f => [f.name, f.type === 'number' ? Number(submitted[f.name]) : submitted[f.name]]));
      for (const f of fields) if (f.required && (body[f.name] == null || body[f.name] === '')) throw Error('Completa ' + f.label);
      setResult((await run(body)) ?? {
        mensaje: 'Operación completada'
      });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return <section className='card mb-3'><div className='card-body'><h3 className='h5'>{title}</h3>{description && <p>{description}</p>}<form onSubmit={submit}><fieldset className='border-0 p-0' disabled={busy}><div className='row g-3'><Fields fields={fields} value={value} onChange={setValue} errors={erroresHorario} /></div><button className='btn btn-primary mt-3' disabled={Object.keys(erroresHorario).length > 0}>{busy ? 'Procesando…' : button}</button></fieldset></form>{error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}<Result data={result} /></div></section>;
}
export default function Tools({
  service,
  api
}) {
  const {
      admin,
      staff,
      canScan
    } = useAccess(),
    event = {
      ...field('eventoId', 'Evento', 'number'),
      managedOnly: true
    };
  if (service === 'qr') return <section>{canScan && <Scan api={api} cameraOnly={!admin} />} {admin && <ActionForm title='Registrar asistencia con código' fields={[field('estudianteId', 'Estudiante', 'number'), field('token', 'Código de asistencia')]} button='Registrar asistencia' run={body => api('/api/qr/validar', {
      method: 'POST',
      body
    })} />} {staff && <ActionForm title='Generar códigos por evento' fields={[event]} button='Generar' run={v => api('/api/qr/eventos/' + v.eventoId + '/generar', {
      method: 'POST'
    })} />}</section>;
  if (service === 'inscripciones') return <><ActionForm title='Buscar inscripción' fields={[field('eventoId', 'Evento', 'number'), field('estudianteId', 'Estudiante', 'number'), {
      ...field('agendaId', 'Agenda', 'number'),
      required: false
    }]} run={v => api('/api/inscripciones/buscar?' + new URLSearchParams(v))} />{staff && <ActionForm title='Consultar inscripción histórica' fields={[field('idHistorial', 'Folio de inscripción', 'number')]} run={v => api('/api/inscripciones/historial/' + v.idHistorial)} />}</>;
  return <section>
 <ActionForm title='Disponibilidad del espacio' fields={[field('espacioId', 'Espacio', 'number'), field('fecha', 'Fecha', 'date'), field('horaInicio', 'Inicio', 'time'), field('horaFin', 'Fin', 'time')]} run={v => {
      if (v.horaFin <= v.horaInicio) throw Error('El fin debe ser posterior al inicio.');
      return api('/api/agenda/disponibilidad?' + new URLSearchParams(v));
    }} />
 {staff && <><ActionForm title='Evaluar clima de una sesión' description='Evalúa el riesgo climático y genera un aviso interno al organizador responsable sin posponer ni modificar la sesión automáticamente.' fields={[field('eventoId', 'Evento', 'number'), field('agendaId', 'Agenda', 'number'), field('sesionId', 'Sesión', 'number')]} button='Evaluar clima' run={v => api('/api/agenda/sesiones/' + v.sesionId + '/evaluar-clima', {
        method: 'POST'
      })} /><ActionForm title='Evaluaciones climáticas' fields={[]} run={() => api('/api/agenda/evaluaciones-clima')} /><ActionForm title='Avisos de agenda' fields={[]} run={() => api('/api/agenda/avisos')} /><ActionForm title='Solicitudes QR pendientes' fields={[]} run={() => api('/api/agenda/qr/pendientes')} /></>}
 {admin && <ActionForm title='Ubicación climática del espacio' fields={[field('espacioId', 'Espacio', 'number'), field('latitud', 'Latitud'), field('longitud', 'Longitud')]} button='Guardar ubicación' run={({
      espacioId,
      ...v
    }) => {
      const body = {
        latitud: Number(v.latitud),
        longitud: Number(v.longitud)
      };
      if (!Number.isFinite(body.latitud) || !Number.isFinite(body.longitud) || Math.abs(body.latitud) > 90 || Math.abs(body.longitud) > 180) throw Error('Coordenadas inválidas.');
      return api('/api/agenda/espacios/' + espacioId + '/ubicacion-clima', {
        method: 'PUT',
        body
      });
    }} />}
 </section>;
}
