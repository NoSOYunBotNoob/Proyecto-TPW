import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Campos from './comunes/CamposFormulario';
import useConsulta from './comunes/useConsulta';
import { campo, lista, opciones, fecha } from './comunes/formatos';
import { obtenerIdentidad, obtenerMensajeError, tieneRol } from '../services/SesionService';
import { esEstudianteParticipante, puede } from '../config/permisos';
import { datos } from '../services/DominioService';
import { actualizarCatalogos } from './comunes/EventosStore';
import { agendaFinalizada } from './operacion/validacionAgenda';
import Result from './operacion/Results';
export default function DetalleEventoComponente() {
  const {
      id
    } = useParams(),
    identidad = obtenerIdentidad(),
    [revision, setRevision] = useState(0),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [busy, setBusy] = useState(false),
    [form, setForm] = useState({}),
    [accion, setAccion] = useState('');
  const consulta = useConsulta('eventos', '/api/evento/' + id, revision),
    evento = consulta.datos,
    espacios = useConsulta('espacios', '/api/espacio');
  const gestor = evento && tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR'),
    historico = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR');
  const historial = useConsulta('eventos', accion === 'historial' && historico ? '/api/evento/' + id + '/historial' : null, revision);
  const programacion = useConsulta('agenda', !historico ? '/api/agenda?publicada=true&eventoId=' + encodeURIComponent(id) : null);
  const agendasPublicadas = lista(programacion.datos).filter(agenda => !agenda.eliminado);
  const eventoVigente = !['CANCELADO', 'FINALIZADO'].includes(evento?.estado) && (historico || programacion.cargando || agendasPublicadas.some(agenda => !agendaFinalizada(agenda)));
  async function ejecutar(e) {
    e.preventDefault();
    if (!gestor) return;
    setBusy(true);
    setError('');
    try {
      let resultado;
      if (accion === 'cancelar') resultado = await datos('agenda', '/api/agenda/evento/' + id + '/cancelar', {
        method: 'PUT'
      });else if (accion === 'sede') resultado = await datos('agenda', '/api/agenda/evento/' + id + '/sede', {
        method: 'PUT',
        body: {
          espacioId: Number(form.espacioId),
          motivo: form.motivo
        }
      });else resultado = await datos('eventos', '/api/evento/' + id + '/estado', {
        method: 'PUT',
        body: {
          estado: accion === 'mantener' ? 'MANTENIDO' : 'FINALIZADO'
        }
      });
      setAviso(resultado?.confirmacionEventos === 'SOLICITADA' ? 'Traslado solicitado; la confirmación del evento está pendiente.' : 'Operación procesada. Revisa la programación y los avisos.');
      setRevision(n => n + 1);
      actualizarCatalogos();
      setAccion('');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  const enlaces = [['agenda', 'Programación', 'verAgenda'], ['inscripciones', 'Inscripciones', 'verInscripciones'], ['qr', 'Accesos QR', 'verQr'], ['asistencia', 'Asistencia', 'verAsistencia'], ['constancias', 'Constancias', 'verConstancias'], ['clima', 'Clima', 'verClima'], ['reportes', 'Reportes', 'reportes']].filter(([ruta]) => !esEstudianteParticipante(identidad) || ruta === 'agenda');
  return <main className='ei-main'><Cabecera titulo={evento?.titulo || 'Detalle del evento'} descripcion={evento?.descripcion}><Link className='btn btn-outline-secondary' to='/eventos'>Volver a eventos</Link></Cabecera>{consulta.cargando && <p role='status'>Cargando evento…</p>}{consulta.error && <p className='alert alert-danger'>{consulta.error}</p>}{aviso && <p className='alert alert-info' role='status'>{aviso}</p>}{evento && <><section className='card mb-4'><div className='card-body'><h2 className='h5'>Acerca de esta actividad</h2><dl className='ei-facts'><div><dt>Lugar</dt><dd>{lista(espacios.datos).find(espacio => String(espacio.id) === String(evento.espacioId))?.nombre || 'Sede por confirmar'}</dd></div><div><dt>Lugares por horario</dt><dd>{evento.cupoMaximo}</dd></div><div><dt>Estado</dt><dd>{({ CANCELADO: 'Cancelado', FINALIZADO: 'Finalizado', MANTENIDO: 'Programado', ACTIVO: 'Programado', CREADO: 'Próximamente' })[evento.estado] || 'Consulta la programación'}</dd></div></dl>{(puede(identidad, 'inscripcionPropia') || puede(identidad, 'solicitudParticipacion')) && eventoVigente && <Link className='btn btn-primary mt-4' to={'/inscripciones?eventoId=' + id}>{puede(identidad, 'solicitudParticipacion') ? 'Solicitar participación' : 'Inscribirme en esta actividad'}</Link>}{!historico && !programacion.cargando && !eventoVigente && agendasPublicadas.length > 0 && <p className='text-body-secondary mt-3 mb-0'>Las fechas de esta actividad ya finalizaron; no admite nuevas inscripciones.</p>}<div className='ei-actions mt-3'>{enlaces.filter(([,, cap]) => puede(identidad, cap)).map(([ruta, label]) => <Link key={ruta} className='btn btn-outline-primary' to={'/' + ruta + '?eventoId=' + id}>{label}</Link>)}</div></div></section>
 {!historico && <section className='card mb-4'><div className='card-body'><h2 className='h5'>Fechas y horarios</h2>{programacion.cargando && <p role='status'>Cargando horarios…</p>}{programacion.error && <p className='alert alert-danger' role='alert'>{programacion.error}</p>}{!programacion.cargando && !programacion.error && !lista(programacion.datos).length && <p>La programación se publicará próximamente.</p>}{lista(programacion.datos).map(agenda => <div className='ei-schedule' key={agenda.id}><p className='fw-semibold'>{fecha(agenda.fechaInicioEfectiva || agenda.fechaInicio)} al {fecha(agenda.fechaFinEfectiva || agenda.fechaFin)} · {agenda.horaInicio?.slice(0, 5)} – {agenda.horaFin?.slice(0, 5)}</p>{(agenda.sesiones || []).filter(sesion => !sesion.eliminado && sesion.modificada).map(sesion => <p key={sesion.id}>Horario actualizado: {fecha(sesion.fecha)} · {sesion.horaInicio?.slice(0, 5)} – {sesion.horaFin?.slice(0, 5)}{sesion.estadoDisponibilidad === 'CANCELADO' ? ' · Sesión cancelada' : ''}</p>)}</div>)}</div></section>}
 {gestor && <div className='ei-actions mb-3'>{[['mantener', 'Mantener evento'], ['sede', 'Cambiar sede'], ['cancelar', 'Cancelar evento'], ['finalizar', 'Finalizar evento']].map(([key, label]) => <button className='btn btn-outline-primary' key={key} onClick={() => {
          setAccion(key);
          setError('');
        }}>{label}</button>)}</div>}{historico && <button className='btn btn-outline-secondary mb-3' onClick={() => setAccion('historial')}>Consultar registro histórico</button>}
 {accion === 'historial' ? <>{historial.error && <p className='alert alert-danger'>{historial.error}</p>}<Result data={historial.datos} /></> : accion && gestor && <form className='card' onSubmit={ejecutar}><div className='card-body'><h2 className='h5'>Confirmar {accion}</h2>{accion === 'sede' ? <Campos campos={[campo('espacioId', 'Nueva sede', 'select', {
            opciones: opciones(lista(espacios.datos).filter(e => e.estado === 'DISPONIBLE' && String(e.id) !== String(evento.espacioId)))
          }), campo('motivo', 'Motivo del traslado', 'textarea', {
            maxLength: 500
          })]} valor={form} onChange={setForm} /> : <p>Este cambio afectará al evento y su programación. ¿Quieres continuar?</p>}{error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}<div className='ei-actions mt-3'><button className='btn btn-primary' disabled={busy}>{busy ? 'Procesando…' : 'Confirmar'}</button><button type='button' className='btn btn-outline-secondary' onClick={() => setAccion('')}>Volver</button></div></div></form>}</>}
 </main>;
}
