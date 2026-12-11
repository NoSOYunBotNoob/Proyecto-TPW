import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Cabecera from './comunes/CabeceraPagina'
import useConsulta from './comunes/useConsulta'
import { useEventos } from './comunes/EventosStore'
import { fecha, lista } from './comunes/formatos'
import { useAccess } from './operacion/accessContext'
import { momentoLocal, sesionFinalizada } from './operacion/validacionAgenda'

export default function ProgramacionPublica() {
  const [params] = useSearchParams(), { eventos } = useEventos(), { canEnroll } = useAccess()
  const [dia, setDia] = useState(''), [busqueda, setBusqueda] = useState(''), [pagina, setPagina] = useState(0)
  const ahora = momentoLocal().instante
  const consulta = useConsulta('agenda', '/api/agenda?publicada=true' + (params.get('eventoId') ? '&eventoId=' + encodeURIComponent(params.get('eventoId')) : ''))
  const filas = lista(consulta.datos).flatMap(agenda => (agenda.sesiones || []).filter(sesion => !sesion.eliminado).map(sesion => ({ ...sesion, eventoId: agenda.eventoId, agendaId: agenda.id })))
    .filter(sesion => (!dia || sesion.fecha === dia) && (eventos.find(evento => String(evento.id) === String(sesion.eventoId))?.titulo || '').toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')))
    .sort((a, b) => (a.fecha + a.horaInicio).localeCompare(b.fecha + b.horaInicio))
  const paginas = Math.max(1, Math.ceil(filas.length / 12)), actual = Math.min(pagina, paginas - 1)
  return <main className='ei-main'><Cabecera titulo='Programación de actividades' descripcion='Consulta cuándo se realizan las actividades y encuentra tu próximo evento.' />
    <div className='row g-3 mb-4'><div className='col-md-8'><label htmlFor='programacion-nombre' className='form-label'>Buscar actividad</label><input className='form-control' id='programacion-nombre' type='search' value={busqueda} onChange={e => { setBusqueda(e.target.value); setPagina(0) }} /></div><div className='col-md-4'><label htmlFor='programacion-dia' className='form-label'>Día</label><input className='form-control' id='programacion-dia' type='date' value={dia} onChange={e => { setDia(e.target.value); setPagina(0) }} /></div></div>
    {consulta.error && <p className='alert alert-danger' role='alert'>{consulta.error}</p>}{consulta.cargando ? <p role='status'>Cargando programación…</p> : <div className='ei-activity-grid'>{!filas.length && <p>No hay sesiones para mostrar con esa búsqueda.</p>}{filas.slice(actual * 12, (actual + 1) * 12).map(sesion => <article key={sesion.id} className='card ei-activity-card'><div className='card-body'><span className='ei-eyebrow'>{fecha(sesion.fecha)}</span><h2 className='h5'>{eventos.find(evento => String(evento.id) === String(sesion.eventoId))?.titulo || 'Actividad de tu comunidad'}</h2><p className='fw-semibold'>{sesion.horaInicio?.slice(0, 5)} – {sesion.horaFin?.slice(0, 5)}</p>{sesion.estadoDisponibilidad === 'CANCELADO' && <p className='text-danger'>Sesión cancelada</p>}{sesion.modificada && <p>Esta sesión cambió de horario. Consulta la programación actualizada antes de asistir.</p>}<div className='ei-actions'><Link className='btn btn-outline-primary' to={'/eventos/' + sesion.eventoId}>Ver actividad</Link>{canEnroll && sesion.estadoDisponibilidad === 'RESERVADO' && !sesionFinalizada(sesion, ahora) && <Link className='btn btn-primary' to={'/inscripciones?eventoId=' + sesion.eventoId}>Quiero participar</Link>}</div></div></article>)}</div>}
    {paginas > 1 && <nav className='ei-pagination mt-4' aria-label='Páginas de la programación'><span>{actual + 1} / {paginas}</span><div className='ei-actions'><button className='btn btn-outline-secondary' disabled={!actual} onClick={() => setPagina(actual - 1)}>Anterior</button><button className='btn btn-outline-secondary' disabled={actual === paginas - 1} onClick={() => setPagina(actual + 1)}>Siguiente</button></div></nav>}
  </main>
}
