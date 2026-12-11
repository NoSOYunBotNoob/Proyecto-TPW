import { useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Cabecera from './comunes/CabeceraPagina'
import Panel from './comunes/PanelLateral'
import Confirmacion from './comunes/Confirmacion'
import useConsulta from './comunes/useConsulta'
import { useEventos } from './comunes/EventosStore'
import { fecha, lista } from './comunes/formatos'
import { obtenerIdentidad, obtenerMensajeError } from '../services/SesionService'
import { esSolicitanteParticipacion } from '../config/permisos'
import { datos } from '../services/DominioService'
import AgendaSchedule from './operacion/AgendaSchedule'
import { agendaFinalizada, momentoLocal } from './operacion/validacionAgenda'
import MiActividadEstudiante from './MiActividadEstudiante'

function estadoHorario(agenda, evento) {
  const momento = momentoLocal().instante
  if (evento?.activo === false || ['CANCELADO', 'FINALIZADO'].includes(evento?.estado) || agenda.estadoDisponibilidad !== 'RESERVADO') return 'Actividad no disponible'
  if (agendaFinalizada(agenda, momento)) return 'Este evento ya finalizó'
  if (!agenda.publicada || !agenda.inscripcionInicio || !agenda.inscripcionFin) return 'Inscripciones no disponibles'
  if (momento < agenda.inscripcionInicio) return 'Inscripciones desde el ' + fecha(agenda.inscripcionInicio)
  if (momento >= agenda.inscripcionFin) return 'Inscripciones cerradas'
  return ''
}
const estadoTexto = estado => ({ INSCRITO: 'Inscripción confirmada', EN_LISTA_ESPERA: 'En lista de espera', CANCELADO: 'Inscripción cancelada' })[estado] || 'Inscripción en revisión'
const estadoSolicitudTexto = estado => ({ PENDIENTE: 'Solicitud pendiente', APROBADA: 'Solicitud aprobada', RECHAZADA: 'Solicitud rechazada', CANCELADA: 'Solicitud cancelada' })[estado] || estado

export default function ParticipacionEstudiante() {
  const [params] = useSearchParams(), identidad = obtenerIdentidad()
  const esSolicitante = esSolicitanteParticipacion(identidad)
  const { eventos, cargando: cargandoEventos, error: errorEventos } = useEventos()
  const [tab, setTab] = useState(params.get('eventoId') ? 'explorar' : 'mis'), [busqueda, setBusqueda] = useState('')
  const [revision, setRevision] = useState(0), [seleccion, setSeleccion] = useState(null), [cancelacion, setCancelacion] = useState(null)
  const [cancelarSolicitud, setCancelarSolicitud] = useState(null)
  const [actividadId, setActividadId] = useState('')
  const [ocupado, setOcupado] = useState(false), [error, setError] = useState(''), [aviso, setAviso] = useState(''), [pagina, setPagina] = useState(0)
  const enviando = useRef(false)
  const propias = useConsulta('inscripciones', '/api/inscripciones?estudianteId=' + encodeURIComponent(identidad.usuarioId), revision)
  const solicitudesConsulta = useConsulta('inscripciones', esSolicitante ? '/api/inscripciones/solicitudes-participacion/me?page=0&size=100' : null, revision)
  const agendasConsulta = useConsulta('agenda', '/api/agenda', revision)
  const asistenciasConsulta = useConsulta('asistencia', '/api/asistencia', revision)
  const constanciasConsulta = useConsulta('constancias', '/api/constancia/estudiante/' + encodeURIComponent(identidad.usuarioId), revision)
  const espacios = useConsulta('espacios', tab === 'explorar' ? '/api/espacio' : null)
  const inscripciones = lista(propias.datos).filter(row => String(row.estudianteId) === String(identidad.usuarioId) && !row.eliminado)
  const solicitudes = lista(solicitudesConsulta.datos)
  const agendasTodas = lista(agendasConsulta.datos)
  const asistenciasPropias = lista(asistenciasConsulta.datos).filter(row => String(row.idEstudiante) === String(identidad.usuarioId) && row.estatus !== 0 && row.asistio)
  const constanciasPropias = lista(constanciasConsulta.datos).filter(row => String(row.idEstudiante) === String(identidad.usuarioId) && row.estatus !== 0)
  const actividad = inscripciones.find(row => String(row.id) === String(actividadId))
  const eventoDe = id => eventos.find(evento => String(evento.id) === String(id))
  const puedeCancelarInscripcion = row => {
    if (!row || !['INSCRITO', 'EN_LISTA_ESPERA'].includes(row.estado)) return false
    if (agendasConsulta.cargando || asistenciasConsulta.cargando || constanciasConsulta.cargando) return false
    if (agendasConsulta.error || asistenciasConsulta.error || constanciasConsulta.error) return false
    if (constanciasPropias.some(c => String(c.idEvento) === String(row.eventoId))) return false
    if (asistenciasPropias.some(a => String(a.idInscripcion) === String(row.id) || String(a.idEvento) === String(row.eventoId))) return false
    const evento = eventoDe(row.eventoId)
    if (['FINALIZADO', 'CANCELADO'].includes(evento?.estado)) return false
    const agenda = agendasTodas.find(a => String(a.id) === String(row.agendaId))
    if (agenda && agendaFinalizada(agenda)) return false
    return true
  }
  const filtroEvento = params.get('eventoId')
  const horarios = agendasTodas.filter(row => {
    if (row.eliminado || !row.publicada) return false
    if (filtroEvento) return String(row.eventoId) === filtroEvento
    const evento = eventoDe(row.eventoId)
    if (evento?.activo === false || ['CANCELADO', 'FINALIZADO'].includes(evento?.estado)) return false
    return !agendaFinalizada(row)
  })
  const disponibles = horarios.filter(row => [eventoDe(row.eventoId)?.titulo, eventoDe(row.eventoId)?.descripcion].join(' ').toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')))
  const misFilas = inscripciones.filter(row => (!params.get('eventoId') || String(row.eventoId) === params.get('eventoId')) && (eventoDe(row.eventoId)?.titulo || '').toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')))
  const misSolicitudes = solicitudes.filter(row => (!params.get('eventoId') || String(row.eventoId) === params.get('eventoId')) && (eventoDe(row.eventoId)?.titulo || '').toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')))
  const filas = tab === 'explorar' ? disponibles : tab === 'solicitudes' ? misSolicitudes : misFilas
  const paginas = Math.max(1, Math.ceil(filas.length / 9)), actual = Math.min(pagina, paginas - 1)

  async function confirmar() {
    if (enviando.current || !seleccion) return
    if (inscripciones.some(row => String(row.agendaId) === String(seleccion.id))) {
      setError('Ya tienes una inscripción en este horario. Consulta su estado en Mis actividades.'); return
    }
    const estado = estadoHorario(seleccion, eventoDe(seleccion.eventoId))
    if (estado) { setError(estado); return }
    enviando.current = true; setOcupado(true); setError(''); setAviso('')
    try {
      if (esSolicitante) {
        await datos('inscripciones', '/api/inscripciones/solicitudes-participacion', {
          method: 'POST',
          body: { agendaId: Number(seleccion.id) },
        })
        setAviso('Tu solicitud de participación fue enviada. El organizador responsable del evento la revisará.')
        setSeleccion(null); setRevision(n => n + 1); setTab('solicitudes'); setPagina(0)
      } else {
        const resultado = await datos('inscripciones', '/api/inscripciones', { method: 'POST', body: {
          eventoId: Number(seleccion.eventoId), agendaId: Number(seleccion.id), estudianteId: Number(identidad.usuarioId),
        } })
        setAviso(resultado?.estado === 'EN_LISTA_ESPERA' ? 'Estás en la lista de espera. Te avisaremos cuando se libere un lugar.' : resultado?.estado === 'INSCRITO' ? 'Tu inscripción está confirmada.' : 'Tu solicitud de inscripción fue recibida. Consulta su estado en Mis actividades.')
        setSeleccion(null); setRevision(n => n + 1); setTab('mis'); setPagina(0)
        setActividadId(resultado?.id || '')
      }
    } catch (fallo) { setError(obtenerMensajeError(fallo)) }
    finally { enviando.current = false; setOcupado(false) }
  }
  async function cancelar() {
    if (enviando.current || !cancelacion) return
    if (!puedeCancelarInscripcion(cancelacion)) {
      setError('No puedes cancelar una inscripción cuando ya registraste asistencia, tienes constancia emitida o el evento ya finalizó.')
      return
    }
    enviando.current = true; setOcupado(true); setError(''); setAviso('')
    try {
      await datos('inscripciones', '/api/inscripciones/' + cancelacion.id, { method: 'DELETE' })
      setCancelacion(null); setActividadId(''); setRevision(n => n + 1); setAviso('Tu inscripción se canceló.')
    } catch (fallo) { setError(obtenerMensajeError(fallo)) }
    finally { enviando.current = false; setOcupado(false) }
  }
  async function confirmarCancelacionSolicitud() {
    if (enviando.current || !cancelarSolicitud) return
    enviando.current = true; setOcupado(true); setError(''); setAviso('')
    try {
      await datos('inscripciones', '/api/inscripciones/solicitudes-participacion/' + cancelarSolicitud.id + '/cancelar', { method: 'PUT' })
      setCancelarSolicitud(null); setRevision(n => n + 1); setAviso('Tu solicitud de participación fue cancelada.')
    } catch (fallo) { setError(obtenerMensajeError(fallo)) }
    finally { enviando.current = false; setOcupado(false) }
  }
  const cargando = cargandoEventos || propias.cargando || (esSolicitante && solicitudesConsulta.cargando) || (tab === 'explorar' && agendasConsulta.cargando)
  const pestanas = [['mis', 'Mis actividades'], ...(esSolicitante ? [['solicitudes', 'Mis solicitudes']] : []), ['explorar', 'Explorar actividades']]
  return <main className='ei-main'>
    <Cabecera titulo='Mi participación' descripcion={esSolicitante ? 'Solicita participación en actividades y continúa aquí cuando el organizador apruebe tu lugar.' : 'Elige una actividad y continúa aquí hasta recibir tu constancia.'} />
    {aviso && <p className='alert alert-success' role='status'>{aviso}</p>}
    {[errorEventos, propias.error, solicitudesConsulta.error, agendasConsulta.error, espacios.error, !seleccion && !cancelacion && !cancelarSolicitud && error].filter(Boolean).map((mensaje, i) => <p className='alert alert-danger' role='alert' key={i}>{mensaje}</p>)}
    {actividad ? <MiActividadEstudiante key={actividad.id} inscripcion={actividad} evento={eventoDe(actividad.eventoId)} onVolver={() => setActividadId('')} onActualizar={() => setRevision(n => n + 1)} onCancelar={() => { setCancelacion(actividad); setError('') }} /> : <>
    <section className='ei-participation-intro mb-4'><h2 className='h5'>Tu próxima experiencia comienza aquí</h2><p className='mb-0'>{esSolicitante ? 'Explora una actividad y envía tu solicitud de participación. Cuando el organizador la apruebe, aparecerá en «Mis actividades» con tu horario, asistencia y constancia.' : 'Explora una actividad, confirma tu inscripción y entra a «Continuar mi actividad». Ahí encontrarás tu horario, el registro de asistencia y tu constancia cuando sea emitida.'}</p></section>
    <div className='ei-personal-tabs' role='group' aria-label='Mi participación'>{pestanas.map(([key, texto]) => <button key={key} className={'btn ' + (tab === key ? 'btn-primary' : 'btn-outline-primary')} aria-pressed={tab === key} onClick={() => { setTab(key); setPagina(0); setError('') }}>{texto}</button>)}</div>
    {params.get('eventoId') && <p>Mostrando {eventoDe(params.get('eventoId'))?.titulo || 'el evento seleccionado'}. <Link to='/inscripciones'>Ver todas mis actividades</Link></p>}
    <label className='form-label' htmlFor='buscar-participacion'>Buscar actividad</label><input id='buscar-participacion' className='form-control mb-4' type='search' placeholder='Nombre de la actividad' value={busqueda} onChange={e => { setBusqueda(e.target.value); setPagina(0) }} />
    {cargando ? <p role='status'>Cargando actividades…</p> : <>
      {!filas.length && <section className='card'><div className='card-body'><h2 className='h5'>{tab === 'mis' ? 'Aún no tienes inscripciones para mostrar' : tab === 'solicitudes' ? 'Aún no tienes solicitudes de participación' : 'No encontramos actividades con esa búsqueda'}</h2><p>{tab === 'explorar' ? 'Prueba con otro nombre o vuelve más tarde para conocer las próximas actividades.' : 'Explora las actividades disponibles y elige el horario que te interese.'}</p>{tab !== 'explorar' && <button className='btn btn-primary' onClick={() => { setTab('explorar'); setPagina(0) }}>Explorar actividades</button>}</div></section>}
      <div className='ei-activity-grid'>{filas.slice(actual * 9, (actual + 1) * 9).map(row => {
        const evento = eventoDe(row.eventoId)
        if (tab === 'solicitudes') {
          const inscripcionAsociada = row.inscripcionId ? inscripciones.find(item => String(item.id) === String(row.inscripcionId)) : null
          return <article className='card ei-activity-card' key={row.id}><div className='card-body'>
            <h2 className='h5'>{evento?.titulo || 'Actividad de tu comunidad'}</h2>
            <AgendaSchedule id={row.agendaId} />
            <p><span className={'badge ' + (row.estado === 'RECHAZADA' || row.estado === 'CANCELADA' ? 'ei-status-danger' : 'ei-status')}>{estadoSolicitudTexto(row.estado)}</span></p>
            <p className='text-body-secondary small'>Solicitada el {fecha(row.fechaSolicitud)}</p>
            {row.motivo && <p className='small mb-0'><strong>Motivo:</strong> {row.motivo}</p>}
            <div className='ei-actions'>
              {inscripcionAsociada && <button className='btn btn-primary' onClick={() => { setActividadId(inscripcionAsociada.id); setAviso(''); setError('') }}>Continuar mi actividad</button>}
              <Link className='btn btn-outline-primary' to={'/eventos/' + row.eventoId}>Conocer la actividad</Link>
              {row.estado === 'PENDIENTE' && <button className='btn btn-outline-danger' disabled={ocupado} onClick={() => { setCancelarSolicitud(row); setError('') }}>Cancelar solicitud</button>}
            </div>
          </div></article>
        }
        const propia = tab === 'explorar' ? inscripciones.find(inscripcion => String(inscripcion.agendaId) === String(row.id)) : row
        const solicitudPendiente = tab === 'explorar' && esSolicitante ? solicitudes.find(item => String(item.agendaId) === String(row.id) && item.estado === 'PENDIENTE') : null
        const restriccion = tab === 'explorar' ? estadoHorario(row, evento) : ''
        return <article className='card ei-activity-card' key={row.id}><div className='card-body'>
          <h2 className='h5'>{evento?.titulo || 'Actividad de tu comunidad'}</h2>
          {tab === 'explorar' ? <><p className='text-body-secondary'>{evento?.descripcion}</p><p><i className='bi bi-geo-alt me-1' aria-hidden='true' />{lista(espacios.datos).find(espacio => String(espacio.id) === String(row.espacioId))?.nombre || 'Consulta la sede en el detalle del evento'}</p><p>{fecha(row.fechaInicioEfectiva || row.fechaInicio)} al {fecha(row.fechaFinEfectiva || row.fechaFin)}</p><p className='fw-semibold'>{row.horaInicio?.slice(0, 5)} – {row.horaFin?.slice(0, 5)}</p>{restriccion && <p className='text-body-secondary'>{restriccion}</p>}</> : <AgendaSchedule id={row.agendaId} />}
          {propia && <p><span className='badge ei-status'>{estadoTexto(propia.estado)}</span>{propia.estado === 'EN_LISTA_ESPERA' && propia.posicionEspera != null && <span className='d-block mt-2'>Tu lugar en espera: {propia.posicionEspera}</span>}</p>}
          {!propia && solicitudPendiente && <p><span className='badge ei-status'>Solicitud pendiente de aprobación</span></p>}
          {propia?.estado === 'CANCELADO' && <p>Si deseas reactivar esta inscripción, comunícate con la organización del evento.</p>}
          <div className='ei-actions'>
            {tab === 'explorar' && !propia && !solicitudPendiente && <button className='btn btn-primary' disabled={ocupado || Boolean(restriccion) || Boolean(propias.error)} onClick={() => { setSeleccion(row); setError('') }}>{esSolicitante ? 'Solicitar participación' : 'Inscribirme'}</button>}
            {tab === 'explorar' && !propia && solicitudPendiente && <button className='btn btn-outline-primary' onClick={() => { setTab('solicitudes'); setPagina(0) }}>Ver mi solicitud</button>}
            {propia && <button className='btn btn-primary' onClick={() => { setActividadId(propia.id); setAviso(''); setError('') }}>Continuar mi actividad</button>}
            <Link className='btn btn-outline-primary' to={'/eventos/' + row.eventoId}>Conocer la actividad</Link>
            {tab === 'mis' && puedeCancelarInscripcion(row) && <button className='btn btn-outline-danger' disabled={ocupado} onClick={() => { setCancelacion(row); setError('') }}>Cancelar inscripción</button>}
          </div>
        </div></article>
      })}</div>
      {paginas > 1 && <nav className='ei-pagination mt-4' aria-label='Páginas de actividades'><span>Página {actual + 1} de {paginas}</span><div className='ei-actions'><button className='btn btn-outline-secondary' disabled={!actual} onClick={() => setPagina(actual - 1)}>Anterior</button><button className='btn btn-outline-secondary' disabled={actual === paginas - 1} onClick={() => setPagina(actual + 1)}>Siguiente</button></div></nav>}
    </>}
    </>}
    <Panel open={Boolean(seleccion)} title={esSolicitante ? 'Enviar solicitud de participación' : 'Confirmar mi inscripción'} onClose={() => { if (!ocupado) setSeleccion(null) }}>
      <h2 className='h5'>{eventoDe(seleccion?.eventoId)?.titulo}</h2><p>{fecha(seleccion?.fechaInicioEfectiva || seleccion?.fechaInicio)} al {fecha(seleccion?.fechaFinEfectiva || seleccion?.fechaFin)} · {seleccion?.horaInicio?.slice(0, 5)} – {seleccion?.horaFin?.slice(0, 5)}</p><p>{esSolicitante ? 'Tu solicitud quedará pendiente hasta que el organizador responsable del evento la resuelva. Mientras tanto no reserva lugar.' : 'Si no hay lugares disponibles, pasarás a la lista de espera.'}</p>{error && <p className='alert alert-danger' role='alert'>{error}</p>}<div className='ei-actions'><button className='btn btn-primary' disabled={ocupado} onClick={confirmar}>{ocupado ? 'Enviando…' : esSolicitante ? 'Enviar solicitud' : 'Confirmar inscripción'}</button><button className='btn btn-outline-secondary' disabled={ocupado} onClick={() => setSeleccion(null)}>Volver</button></div>
    </Panel>
    <Confirmacion abierto={Boolean(cancelacion)} titulo='Cancelar mi inscripción' mensaje={'¿Quieres cancelar tu inscripción a ' + (eventoDe(cancelacion?.eventoId)?.titulo || 'esta actividad') + '? Se liberará tu lugar.'} ocupado={ocupado} error={error} onCerrar={() => setCancelacion(null)} onConfirmar={cancelar} />
    <Confirmacion abierto={Boolean(cancelarSolicitud)} titulo='Cancelar solicitud de participación' mensaje={'¿Quieres cancelar tu solicitud para ' + (eventoDe(cancelarSolicitud?.eventoId)?.titulo || 'esta actividad') + '?'} ocupado={ocupado} error={error} onCerrar={() => setCancelarSolicitud(null)} onConfirmar={confirmarCancelacionSolicitud} />
  </main>
}
