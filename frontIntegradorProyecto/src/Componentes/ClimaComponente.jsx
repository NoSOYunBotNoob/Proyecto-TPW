import { useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Tabla from './comunes/TablaDatos';
import Campos from './comunes/CamposFormulario';
import Confirmacion from './comunes/Confirmacion';
import useConsulta from './comunes/useConsulta';
import { campo, lista, opciones, fecha } from './comunes/formatos';
import { useEventos } from './comunes/EventosStore';
import { tieneRol, obtenerMensajeError } from '../services/SesionService';
import { datos } from '../services/DominioService';
import { consultarClima, eliminarConsultaClima, evaluarClimaSesion } from '../services/ClimaService';
import { ActionForm } from './operacion/Tools';
import { field } from './operacion/schemas';
export default function ClimaComponente() {
  const [params] = useSearchParams(),
    {
      eventos
    } = useEventos(),
    [form, setForm] = useState({
      eventoId: params.get('eventoId') || ''
    }),
    [alertas, setAlertas] = useState(false),
    [revision, setRevision] = useState(0),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [baja, setBaja] = useState(null);
  const consulta = useConsulta('clima', alertas ? '/api/clima/alertas' : form.eventoId ? '/api/clima/evento/' + form.eventoId : '/api/clima/historial', revision);
  async function consultar(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await consultarClima(form.eventoId);
      setRevision(n => n + 1);
      setAviso('Consulta climática guardada. Esta consulta no cambia la programación.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  async function eliminar() {
    setBusy(true);
    setError('');
    try {
      await eliminarConsultaClima(baja.id);
      setBaja(null);
      setRevision(n => n + 1);
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  return <main className='ei-main'><Cabecera titulo='Clima' descripcion='Consulta el pronóstico y evalúa el riesgo de las sesiones.' />
 <section className='card mb-4'><div className='card-body'><form onSubmit={consultar}><Campos campos={[campo('eventoId', 'Evento a cargo', 'select', {
            opciones: opciones(eventos)
          })]} valor={form} onChange={setForm} /><div className='ei-actions mt-3'><button className='btn btn-primary' disabled={busy || !form.eventoId}>Consultar pronóstico actual</button><label className='form-check'><input className='form-check-input' type='checkbox' checked={alertas} onChange={e => setAlertas(e.target.checked)} />Solo alertas</label><button type='button' className='btn btn-outline-secondary' onClick={() => setRevision(n => n + 1)}>Actualizar historial</button></div></form></div></section>
 {aviso && <p className='alert alert-info'>{aviso}</p>}{[error, consulta.error].filter(Boolean).map((e, i) => <p className='alert alert-danger' key={i}>{e}</p>)}
 {consulta.cargando ? <p role='status'>Cargando clima…</p> : <Tabla filas={lista(consulta.datos).filter(r => !form.eventoId || String(r.eventoId) === String(form.eventoId))} columnas={[{
      clave: 'eventoId',
      titulo: 'Evento',
      render: r => eventos.find(e => e.id === r.eventoId)?.titulo || 'Evento #' + r.eventoId
    }, {
      clave: 'fechaConsulta',
      titulo: 'Consulta',
      render: r => fecha(r.fechaConsulta)
    }, {
      clave: 'temperatura',
      titulo: 'Temperatura °C'
    }, {
      clave: 'probabilidadLluvia',
      titulo: 'Probabilidad de lluvia'
    }, {
      clave: 'condicionClimatica',
      titulo: 'Condición',
      render: r => r.condicionClimatica?.nombre || '—'
    }, {
      clave: 'alertaRiesgo',
      titulo: 'Riesgo',
      render: r => r.alertaRiesgo ? 'En riesgo' : 'Sin alerta'
    }]} acciones={r => <>{tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR') && <Link className='btn btn-sm btn-outline-primary' to={'/eventos/' + r.eventoId}>Decisiones del evento</Link>}{tieneRol('ROLE_ADMINISTRADOR') && <button className='btn btn-sm btn-outline-danger' onClick={() => setBaja(r)}>Dar de baja</button>}</>} />}
 <section className='mt-4'><ActionForm title='Evaluar riesgo de una sesión' description='Evalúa el riesgo climático y genera un aviso interno al organizador responsable sin posponer ni modificar la sesión automáticamente. Las decisiones sobre el evento se realizan manualmente.' fields={[field('eventoId', 'Evento', 'number'), field('agendaId', 'Agenda', 'number'), field('sesionId', 'Sesión', 'number')]} button='Evaluar sesión' run={v => evaluarClimaSesion(v.sesionId)} /><ActionForm title='Historial de evaluaciones por sesión' fields={[]} run={() => datos('agenda', '/api/agenda/evaluaciones-clima')} /></section>
 <Confirmacion abierto={Boolean(baja)} titulo='Dar de baja consulta climática' mensaje='¿Quieres eliminar esta consulta climática?' error={error} ocupado={busy} onCerrar={() => setBaja(null)} onConfirmar={eliminar} /></main>;
}
