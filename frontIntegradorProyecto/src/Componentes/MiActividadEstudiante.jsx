import { useEffect, useRef, useState } from 'react'
import Panel from './comunes/PanelLateral'
import useConsulta from './comunes/useConsulta'
import useArchivo from './comunes/useArchivo'
import { fecha, lista } from './comunes/formatos'
import { datos } from '../services/DominioService'
import { obtenerIdentidad } from '../services/SesionService'
import { obtenerPdfConstancia } from '../services/ConstanciaService'
import QrScan from './operacion/QrScan'
import { agendaFinalizada, momentoLocal } from './operacion/validacionAgenda'

const inicio = sesion => sesion.fecha + 'T' + sesion.horaInicio
const cierre = sesion => sesion.fecha + 'T' + sesion.horaFin

export default function MiActividadEstudiante({ inscripcion, evento, onVolver, onActualizar, onCancelar }) {
  const identidad = obtenerIdentidad(), titulo = useRef(null)
  const [revision, setRevision] = useState(0), [ahora, setAhora] = useState(() => momentoLocal().instante)
  const [escaner, setEscaner] = useState(null), [aviso, setAviso] = useState(''), [pagina, setPagina] = useState(0)
  const agenda = useConsulta('agenda', '/api/agenda/' + inscripcion.agendaId, revision)
  const asistencias = useConsulta('asistencia', '/api/asistencia/evento/' + inscripcion.eventoId + '/estudiante/' + identidad.usuarioId, revision)
  const resumen = useConsulta('asistencia', '/api/asistencia/evento/' + inscripcion.eventoId + '/estudiante/' + identidad.usuarioId + '/resumen', revision)
  const documentos = useConsulta('constancias', '/api/constancia/estudiante/' + identidad.usuarioId, revision)
  const { url: pdf, error: errorPdf, abrir: abrirPdf, cerrar: cerrarPdf } = useArchivo()
  useEffect(() => {
    titulo.current?.focus()
    // Reloj local para abrir/cerrar la acción; no consulta periódicamente los servicios.
    const reloj = setInterval(() => setAhora(momentoLocal().instante), 1000)
    return () => clearInterval(reloj)
  }, [])
  const corresponde = String(agenda.datos?.eventoId) === String(inscripcion.eventoId) && String(inscripcion.estudianteId) === String(identidad.usuarioId)
  const sesiones = corresponde ? lista(agenda.datos?.sesiones).filter(sesion => !sesion.eliminado && String(sesion.agendaId) === String(inscripcion.agendaId) && String(sesion.eventoId) === String(inscripcion.eventoId)).sort((a, b) => inicio(a).localeCompare(inicio(b))) : []
  const reservadas = sesiones.filter(sesion => sesion.estadoDisponibilidad === 'RESERVADO')
  const entradas = lista(asistencias.datos).filter(row => String(row.idInscripcion) === String(inscripcion.id) && String(row.idEstudiante) === String(identidad.usuarioId) && row.estatus !== 0 && row.asistio)
  const asistio = sesion => entradas.some(row => String(row.sesionId) === String(sesion.id))
  const vigentes = reservadas.filter(sesion => inicio(sesion) <= ahora && ahora < cierre(sesion))
  const actual = vigentes.length === 1 ? vigentes[0] : null
  const proxima = reservadas.find(sesion => inicio(sesion) > ahora)
  const constancia = lista(documentos.datos).find(row => String(row.idEvento) === String(inscripcion.eventoId) && String(row.idEstudiante) === String(identidad.usuarioId) && row.estatus !== 0)
  const confirmada = inscripcion.estado === 'INSCRITO'
  const cancelada = inscripcion.estado === 'CANCELADO' || evento?.estado === 'CANCELADO'
  const cargando = agenda.cargando || asistencias.cargando
  const disponible = confirmada && !cancelada && corresponde && !cargando && !agenda.error && !asistencias.error && actual && !asistio(actual)
  const terminadas = (reservadas.length > 0 && reservadas.every(sesion => cierre(sesion) <= ahora)) || agendaFinalizada(agenda.datos, ahora)
  const puedeCancelar = ['INSCRITO', 'EN_LISTA_ESPERA'].includes(inscripcion.estado)
    && !agenda.cargando && !asistencias.cargando && !documentos.cargando
    && !agenda.error && !asistencias.error && !documentos.error
    && !constancia && entradas.length === 0 && !terminadas && !['FINALIZADO', 'CANCELADO'].includes(evento?.estado)
  const etapa = constancia ? 4 : !confirmada || cancelada ? 1 : reservadas.some(sesion => inicio(sesion) <= ahora) ? 3 : 2
  const paginas = Math.max(1, Math.ceil(sesiones.length / 6)), paginaActual = Math.min(pagina, paginas - 1)
  let indicacion = 'Consulta la programación y prepárate para tu actividad.'
  if (cancelada) indicacion = 'Esta inscripción o actividad está cancelada. Si necesitas ayuda, comunícate con la organización.'
  else if (inscripcion.estado === 'EN_LISTA_ESPERA') indicacion = 'Estás en lista de espera. Cuando tengas un lugar confirmado podrás registrar tu asistencia.'
  else if (constancia) indicacion = 'Tu constancia ya fue emitida. Puedes consultarla y descargarla aquí.'
  else if (disponible) indicacion = 'Tu sesión está en curso. Escanea el código que te comparta la organización para registrar tu asistencia.'
  else if (actual && asistio(actual)) indicacion = 'Ya registraste tu asistencia a esta sesión. Revisa si tienes próximas sesiones pendientes.'
  else if (proxima) indicacion = 'Tu inscripción está confirmada. El registro de asistencia se habilitará cuando comience tu próxima sesión.'
  else if (terminadas && resumen.datos?.cumple) indicacion = 'Cumples la asistencia requerida. Tu constancia estará aquí cuando el organizador la emita.'
  else if (terminadas) indicacion = 'Las sesiones terminaron. Consulta tu asistencia; si falta algún registro, comunícate con la organización.'

  async function escanear(path, opciones) {
    const momento = momentoLocal().instante
    if (path !== '/api/qr/escanear' || !disponible || !actual || momento < inicio(actual) || momento >= cierre(actual)) throw new Error('El registro de asistencia solo está disponible durante tu sesión. Actualiza tu actividad para revisar el horario.')
    opciones.body.set('estudianteId', String(identidad.usuarioId))
    return datos('qr', path, opciones)
  }
  function registrada(resultado) {
    const coincide = String(resultado.inscripcionId) === String(inscripcion.id) && String(resultado.eventoId) === String(inscripcion.eventoId) && String(resultado.sesionId) === String(actual?.id)
    setAviso(!resultado.asistio ? 'No se confirmó la asistencia. Actualiza tu actividad para revisar el estado.' : !coincide ? 'El código corresponde a otra de tus actividades. La asistencia se registró allí; revisa tus actividades.' : resultado.registradaAhora ? 'Tu asistencia está registrada. Puedes continuar con tu actividad.' : 'Tu asistencia a esta sesión ya estaba registrada.')
    setEscaner(null); setRevision(n => n + 1)
  }
  function actualizar() { setEscaner(null); setRevision(n => n + 1); onActualizar() }
  return <section aria-labelledby='mi-actividad-titulo'>
    <div className='ei-actions mb-3'><button className='btn btn-outline-secondary' onClick={onVolver}><i className='bi bi-arrow-left me-2' aria-hidden='true' />Mis actividades</button><button className='btn btn-outline-primary' onClick={actualizar} disabled={cargando}>Actualizar mi estado</button></div>
    <h2 className='h3 ei-journey-title' id='mi-actividad-titulo' tabIndex={-1} ref={titulo}>{evento?.titulo || 'Mi actividad'}</h2>
    <ol className='ei-journey-steps' aria-label='Tu recorrido en esta actividad'>{['Inscripción', 'Prepararme', 'Asistencia', 'Constancia'].map((texto, index) => <li key={texto} className={index + 1 === etapa ? 'is-current' : index + 1 < etapa ? 'is-done' : ''} aria-current={index + 1 === etapa ? 'step' : undefined}><span aria-hidden='true'>{index + 1 < etapa ? <i className='bi bi-check-lg' /> : index + 1}</span><strong>{texto}</strong></li>)}</ol>
    {aviso && <p className='alert alert-info' role='status'>{aviso}</p>}
    {[agenda.error, asistencias.error, resumen.error, documentos.error, errorPdf].filter(Boolean).map((mensaje, index) => <p key={index} className='alert alert-danger' role='alert'>{mensaje}</p>)}
    <section className='card ei-next-step mb-4'><div className='card-body'><p className='ei-eyebrow'>Tu siguiente paso</p><h3 className='h5'>{cancelada ? 'Actividad cancelada' : constancia ? 'Consulta tu constancia' : disponible ? 'Registra tu asistencia' : inscripcion.estado === 'EN_LISTA_ESPERA' ? 'Espera la confirmación de tu lugar' : actual && asistio(actual) ? 'Disfruta tu actividad' : terminadas ? 'Revisa tu cierre de participación' : 'Prepárate para tu sesión'}</h3>
      {cargando ? <p role='status'>Revisando tu programación y asistencia…</p> : <p>{indicacion}</p>}
      {inscripcion.estado === 'EN_LISTA_ESPERA' && inscripcion.posicionEspera != null && <p className='fw-semibold'>Tu lugar en espera: {inscripcion.posicionEspera}</p>}
      {proxima && !cancelada && confirmada && <p className='ei-upcoming'><i className='bi bi-calendar-event me-2' aria-hidden='true' />Próxima sesión: <strong>{fecha(proxima.fecha)} · {proxima.horaInicio.slice(0, 5)} – {proxima.horaFin.slice(0, 5)}</strong></p>}
      {disponible && <button className='btn btn-primary' onClick={() => setEscaner(valor => valor === actual.id ? null : actual.id)} aria-expanded={escaner === actual.id}>{escaner === actual.id ? 'Cerrar registro' : 'Registrar mi asistencia con QR'}</button>}
      {constancia && <button className='btn btn-primary' onClick={() => abrirPdf(() => obtenerPdfConstancia(constancia.id))}>Ver mi constancia</button>}
    </div></section>
    {escaner === actual?.id && disponible && <div className='mb-4'><QrScan api={escanear} cameraOnly onRegistrada={registrada} regreso='/inscripciones' /></div>}
    <section className='card mb-4'><div className='card-body'><h3 className='h5'>Mis sesiones y asistencia</h3><p>Participa en las sesiones requeridas. El organizador emitirá tu constancia cuando cumplas las condiciones.</p>
      {agenda.cargando ? <p role='status'>Cargando sesiones…</p> : !sesiones.length ? <p>Aún no hay sesiones para mostrar. Actualiza más tarde para revisar la programación.</p> : <ul className='ei-journey-sessions'>{sesiones.slice(paginaActual * 6, (paginaActual + 1) * 6).map(sesion => <li key={sesion.id}><div><strong>{fecha(sesion.fecha)}</strong><span>{sesion.horaInicio.slice(0, 5)} – {sesion.horaFin.slice(0, 5)}</span>{sesion.modificada && <small>Horario actualizado</small>}</div><span className={'badge ' + (sesion.estadoDisponibilidad === 'CANCELADO' ? 'ei-status-danger' : 'ei-status')}>{sesion.estadoDisponibilidad === 'CANCELADO' ? 'Cancelada' : sesion.estadoDisponibilidad === 'POSPUESTO' ? 'Pospuesta' : sesion.estadoDisponibilidad !== 'RESERVADO' ? 'No disponible' : asistencias.cargando || asistencias.error ? 'Asistencia por consultar' : asistio(sesion) ? 'Asistencia registrada' : !confirmada ? 'Inscripción no confirmada' : inicio(sesion) <= ahora && ahora < cierre(sesion) ? 'En curso' : cierre(sesion) <= ahora ? 'Sin asistencia registrada' : 'Próximamente'}</span></li>)}</ul>}
      {paginas > 1 && <nav className='ei-pagination mt-3' aria-label='Páginas de mis sesiones'><span>{paginaActual + 1} / {paginas}</span><div className='ei-actions'><button className='btn btn-outline-secondary' disabled={!paginaActual} onClick={() => setPagina(paginaActual - 1)}>Anterior</button><button className='btn btn-outline-secondary' disabled={paginaActual === paginas - 1} onClick={() => setPagina(paginaActual + 1)}>Siguiente</button></div></nav>}
      {resumen.datos && <p className='mt-3 mb-0'>En este evento llevas <strong>{resumen.datos.sesionesAsistidas ?? 0} de {resumen.datos.totalSesiones ?? 0}</strong> sesiones asistidas.</p>}
    </div></section>
    {!constancia && <section className='card mb-4'><div className='card-body'><h3 className='h5'>Mi constancia</h3>{documentos.cargando ? <p role='status'>Consultando tu constancia…</p> : <p className='mb-0'>{resumen.datos?.cumple ? 'Ya cumples la asistencia requerida. Cuando la organización emita tu constancia, podrás descargarla desde aquí.' : 'Tu constancia aparecerá aquí después de cumplir las condiciones y de que el organizador la emita.'}</p>}</div></section>}
    {puedeCancelar && <details className='ei-advanced'><summary>Necesito cancelar mi inscripción</summary><p className='mt-2'>Se liberará tu lugar en esta actividad.</p><button className='btn btn-outline-danger' onClick={onCancelar}>Cancelar mi inscripción</button></details>}
    <Panel open={Boolean(pdf)} title='Mi constancia' wide onClose={cerrarPdf} footer={pdf && <a className='btn btn-primary' href={pdf} download='mi-constancia.pdf'>Descargar constancia</a>}>{pdf && <iframe className='ei-documento' src={pdf} title='Mi constancia de participación' />}</Panel>
  </section>
}
