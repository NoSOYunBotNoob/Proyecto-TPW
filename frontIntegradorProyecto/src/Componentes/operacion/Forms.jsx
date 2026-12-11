import { useId, useState } from 'react';
import { RelationField } from './RelationFields';
import { readable } from './presentation.mjs';
import { momentoLocal, sumarDiasIso, validarAgenda } from './validacionAgenda';
import { useEventos } from '../comunes/EventosStore';
import useConsulta from '../comunes/useConsulta';
import { lista } from '../comunes/formatos';
import { datos } from '../../services/DominioService';

export function Fields({
  fields,
  value,
  onChange,
  errors = {}
}) {
  const prefix = useId();
  return fields.map(f => {
    const id = `${prefix}-${f.name}`, error = errors[f.name];
    if (['eventoId', 'espacioId', 'agendaId', 'estudianteId', 'sesionId'].includes(f.name) || f.name === 'fechaEvento' && f.required) return <RelationField key={f.name} field={f} value={value} onChange={onChange} />;
    return <div className={f.className || (f.type === 'checkbox' ? 'col-12' : 'col-md-6')} key={f.name}>
   {f.type === 'checkbox' ? <div className="form-check mt-2"><input id={id} className="form-check-input" type="checkbox" checked={Boolean(value[f.name])} disabled={f.disabled} onChange={e => onChange({
          ...value,
          [f.name]: e.target.checked
        })} /><label className="form-check-label" htmlFor={id}>{f.label}</label></div> : <><label className="form-label" htmlFor={id}>{f.label}{f.required ? ' *' : ''}</label>{f.type === 'select' ? <select id={id} className={"form-select" + (error ? " is-invalid" : "")} aria-invalid={Boolean(error)} disabled={f.disabled} aria-describedby={[error && `${id}-error`, f.help && `${id}-help`].filter(Boolean).join(" ") || undefined} required={f.required} value={value[f.name] ?? ''} onChange={e => onChange({
          ...value,
          [f.name]: e.target.value
        })}><option value="">{f.placeholder || (f.required ? 'Seleccionar' : 'Sin especificar')}</option>{f.options.map(o => <option key={typeof o === 'object' ? o.value : o} value={typeof o === 'object' ? o.value : o}>{typeof o === 'object' ? o.label : readable(o)}</option>)}</select> : <input id={id} className={"form-control" + (error ? " is-invalid" : "")} aria-invalid={Boolean(error)} aria-describedby={[error && `${id}-error`, f.help && `${id}-help`].filter(Boolean).join(" ") || undefined} placeholder={f.placeholder} type={f.type} required={f.required} disabled={f.disabled} min={f.min ?? (f.type === 'number' ? ['page', 'revisionEsperada'].includes(f.name) ? 0 : 1 : undefined)} max={f.max} step={f.type === 'number' ? 1 : undefined} maxLength={f.maxLength} value={value[f.name] ?? ''} onChange={e => onChange({
          ...value,
          [f.name]: e.target.value
        })} />}</>}
   {error && <span id={`${id}-error`} className='ei-field-error' role='status'>{error}</span>}
   {f.help && <div id={`${id}-help`} className="form-text">{f.help}</div>}
  </div>;
  });
}

function contarDias(inicio, fin) {
  if (!inicio || !fin || fin < inicio) return 0;
  return Math.round((Date.parse(`${fin}T00:00:00Z`) - Date.parse(`${inicio}T00:00:00Z`)) / 86400000) + 1;
}

export function AgendaFields({
  fields,
  value,
  onChange,
  editing
}) {
  const { eventos } = useEventos();
  const espacios = useConsulta('espacios', '/api/espacio');
  const [dispEstado, setDispEstado] = useState(null);
  const [dispCargando, setDispCargando] = useState(false);

  const valorNormalizado = {
    ...value,
    estadoDisponibilidad: 'RESERVADO',
    publicada: true,
  };
  const errores = validarAgenda(valorNormalizado, editing);
  const evento = eventos.find(e => String(e.id) === String(valorNormalizado.eventoId));
  const espacio = lista(espacios.datos).find(s => String(s.id) === String(evento?.espacioId));
  const totalSesiones = contarDias(valorNormalizado.fechaInicio, valorNormalizado.fechaFin);

  function actualizar(parche) {
    setDispEstado(null);
    const siguiente = {
      ...valorNormalizado,
      ...parche,
      estadoDisponibilidad: 'RESERVADO',
      publicada: true,
    };
    if (parche.fechaInicio && (!siguiente.fechaFin || siguiente.fechaFin < parche.fechaInicio)) {
      siguiente.fechaFin = parche.fechaInicio;
    }
    onChange(siguiente);
  }

  function aplicarDuracionDias(dias) {
    const base = valorNormalizado.fechaInicio || momentoLocal().fecha;
    actualizar({
      fechaInicio: base,
      fechaFin: sumarDiasIso(base, dias - 1),
    });
  }

  function aplicarHorarioRapido(horaInicio, horaFin) {
    actualizar({ horaInicio, horaFin });
  }

  function ajustarInscripcionesHastaInicio() {
    const ahora = momentoLocal();
    const inicioVentana = `${ahora.fecha}T${ahora.hora}`;
    const fechaObjetivo = valorNormalizado.fechaInicio || ahora.fecha;
    const horaObjetivo = (valorNormalizado.horaInicio || '09:00').slice(0, 5);
    const finPropuesto = `${fechaObjetivo}T${horaObjetivo}`;
    actualizar({
      inscripcionInicio: valorNormalizado.inscripcionInicio || inicioVentana,
      inscripcionFin: finPropuesto > (valorNormalizado.inscripcionInicio || inicioVentana)
        ? finPropuesto
        : `${valorNormalizado.fechaFin || fechaObjetivo}T${(valorNormalizado.horaFin || '23:59').slice(0, 5)}`,
    });
  }

  async function comprobarDisponibilidad() {
    if (!espacio?.id || !valorNormalizado.fechaInicio || !valorNormalizado.horaInicio || !valorNormalizado.horaFin) return;
    setDispCargando(true);
    try {
      const qs = new URLSearchParams({
        espacioId: String(espacio.id),
        fecha: valorNormalizado.fechaInicio,
        horaInicio: valorNormalizado.horaInicio.slice(0, 5),
        horaFin: valorNormalizado.horaFin.slice(0, 5),
      }).toString();
      const res = await datos('agenda', `/api/agenda/disponibilidad?${qs}`);
      setDispEstado(res);
    } catch (e) {
      setDispEstado({ error: e.message || 'No fue posible verificar disponibilidad.' });
    } finally {
      setDispCargando(false);
    }
  }

  const camposEvento = fields.filter(f => f.name === 'eventoId').map(f => ({
    ...f,
    disabled: Boolean(editing),
    help: editing ? 'El evento de una agenda existente no se puede cambiar.' : 'El espacio del horario se asigna automáticamente desde el evento.',
  }));

  const camposHorario = fields
    .filter(f => ['fechaInicio', 'fechaFin', 'horaInicio', 'horaFin'].includes(f.name))
    .map(f => ({
      ...f,
      min: ['fechaInicio', 'fechaFin'].includes(f.name) && !editing ? momentoLocal().fecha : f.min,
    }));

  const camposConvocatoria = fields.filter(f => ['inscripcionInicio', 'inscripcionFin'].includes(f.name));

  return (
    <>
      <fieldset className='ei-form-section'>
        <legend>1. Evento y sede asignada</legend>
        <div className='row g-3'>
          <Fields fields={camposEvento} value={valorNormalizado} onChange={actualizar} errors={errores} />
        </div>
        {evento && (
          <div className='ei-schedule-venue-card mt-3'>
            <div>
              <strong><i className='bi bi-geo-alt me-1' aria-hidden='true' />{espacio?.nombre || `Espacio #${evento.espacioId}`}</strong>
              {espacio?.ubicacionFisica && <small className='d-block text-secondary'>{espacio.ubicacionFisica}</small>}
            </div>
            <div className='d-flex flex-wrap gap-2'>
              <span className='badge ei-status-neutral'>Cupo: {evento.cupoMaximo}</span>
              <span className={'badge ' + (espacio?.esAlAireLibre ?? evento.esAlAireLibre ? 'ei-status-warning' : 'ei-status')}>
                {espacio?.esAlAireLibre ?? evento.esAlAireLibre ? 'Al aire libre' : 'Interior'}
              </span>
            </div>
          </div>
        )}
      </fieldset>

      <fieldset className='ei-form-section'>
        <div className='d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2'>
          <legend className='mb-0'>2. Fechas y horario diario</legend>
          {totalSesiones > 0 && (
            <span className='badge ei-status'>
              {totalSesiones === 1 ? '1 sesión programada' : `${totalSesiones} sesiones diarias`}
            </span>
          )}
        </div>
        <p className='form-text mt-0 mb-3'>
          Se genera una sesión por cada día del rango seleccionado. Luego podrás ajustar sesiones individuales desde el calendario.
        </p>

        <div className='ei-quick-filters mb-3 mt-0' role='group' aria-label='Duración rápida'>
          <span>Duración</span>
          <button type='button' onClick={() => aplicarDuracionDias(1)}>1 día</button>
          <button type='button' onClick={() => aplicarDuracionDias(2)}>2 días</button>
          <button type='button' onClick={() => aplicarDuracionDias(3)}>3 días</button>
          <button type='button' onClick={() => aplicarDuracionDias(5)}>5 días</button>
          <span>Horario</span>
          <button type='button' onClick={() => aplicarHorarioRapido('09:00', '11:00')}>09:00–11:00</button>
          <button type='button' onClick={() => aplicarHorarioRapido('12:00', '14:00')}>12:00–14:00</button>
          <button type='button' onClick={() => aplicarHorarioRapido('16:00', '18:00')}>16:00–18:00</button>
        </div>

        <div className='row g-3'>
          <Fields fields={camposHorario} value={valorNormalizado} onChange={actualizar} errors={errores} />
        </div>

        {espacio?.id && valorNormalizado.fechaInicio && valorNormalizado.horaInicio && valorNormalizado.horaFin && !errores.horaInicio && !errores.horaFin && (
          <div className='mt-3 d-flex align-items-center flex-wrap gap-2'>
            <button
              type='button'
              className='btn btn-sm btn-outline-primary'
              disabled={dispCargando}
              onClick={comprobarDisponibilidad}
            >
              <i className='bi bi-calendar-check me-1' aria-hidden='true' />
              {dispCargando ? 'Verificando…' : 'Comprobar disponibilidad del espacio'}
            </button>
            {dispEstado && !dispEstado.error && (
              <span className={'badge ' + (dispEstado.disponible ? 'ei-status' : 'ei-status-danger')}>
                {dispEstado.disponible
                  ? `Disponible el ${valorNormalizado.fechaInicio}`
                  : `Ocupado el ${valorNormalizado.fechaInicio} en ese horario`}
              </span>
            )}
            {dispEstado?.error && <span className='text-danger small'>{dispEstado.error}</span>}
          </div>
        )}
      </fieldset>

      <fieldset className='ei-form-section'>
        <legend>3. Apertura y cierre de inscripciones</legend>

        <div className='ei-quick-filters mb-3 mt-0' role='group' aria-label='Ventana rápida de inscripción'>
          <span>Inscripciones</span>
          <button type='button' onClick={ajustarInscripcionesHastaInicio}>Hasta iniciar el evento</button>
        </div>

        <div className='row g-3'>
          <Fields fields={camposConvocatoria} value={valorNormalizado} onChange={actualizar} errors={errores} />
        </div>
      </fieldset>
    </>
  );
}
