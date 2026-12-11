import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import Cabecera from './comunes/CabeceraPagina'
import useConsulta from './comunes/useConsulta'
import { fecha, lista } from './comunes/formatos'
import { obtenerIdentidad, tieneRol } from '../services/SesionService'
import { puede, puedeParticipar } from '../config/permisos'
import { momentoLocal, sumarDiasIso } from './operacion/validacionAgenda'

const ESTADO_SESION = {
  RESERVADO: 'Programada',
  POSPUESTO: 'Pospuesta',
  CANCELADO: 'Cancelada',
  BLOQUEADO: 'No disponible',
}

function DetalleCatalogoPublico({ id }) {
  const identidad = obtenerIdentidad()
  const sesionActiva = Boolean(identidad?.usuarioId)
  const staff = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR')
  const consulta = useConsulta('eventos', '/api/publico/eventos/' + encodeURIComponent(id))
  const evento = consulta.datos

  return (
    <main className='ei-main'>
      <Cabecera
        seccion={evento?.categoria || 'Eventos'}
        titulo={evento?.titulo || 'Detalle del evento'}
        descripcion={evento?.descripcion || 'Consulta fechas, horarios y sedes disponibles.'}
      >
        <Link className='btn btn-outline-secondary' to='/catalogo'>Volver a eventos</Link>
      </Cabecera>

      {consulta.cargando && <p role='status'>Cargando información del evento…</p>}
      {consulta.error && <p className='alert alert-danger' role='alert'>{consulta.error}</p>}

      {evento && (
        <>
          <section className='card ei-pub-detail-card mb-4'>
            <div className='card-body'>
              <h2 className='h5 mb-3'>Información general</h2>
              <dl className='ei-facts'>
                <div>
                  <dt>Categoría</dt>
                  <dd>{evento.categoria || 'Comunidad ITCH'}</dd>
                </div>
                <div>
                  <dt>Sede principal</dt>
                  <dd>
                    {evento.sede?.nombre || 'Sede por confirmar'}
                    {evento.sede?.ubicacion ? ' · ' + evento.sede.ubicacion : ''}
                  </dd>
                </div>
                <div>
                  <dt>Próxima sesión</dt>
                  <dd>{evento.proximaSesion ? fecha(evento.proximaSesion) : 'Por confirmar'}</dd>
                </div>
                <div>
                  <dt>Estado</dt>
                  <dd>{evento.estado || 'Programado'}</dd>
                </div>
              </dl>

              <div className='ei-actions mt-4'>
                {!sesionActiva && (
                  <>
                    <Link className='btn btn-primary' to='/login'>Iniciar sesión para participar</Link>
                    <Link className='btn btn-outline-primary' to='/registro'>Crear cuenta</Link>
                  </>
                )}
                {sesionActiva && puedeParticipar(identidad) && (
                  <Link className='btn btn-primary' to={'/inscripciones?eventoId=' + evento.id}>
                    {puede(identidad, 'solicitudParticipacion') ? 'Solicitar participación' : 'Inscribirme'}
                  </Link>
                )}
                {sesionActiva && staff && (
                  <Link className='btn btn-outline-primary' to={'/eventos/' + evento.id}>
                    Abrir gestión del evento
                  </Link>
                )}
              </div>
            </div>
          </section>

          <section className='card ei-pub-detail-card'>
            <div className='card-body'>
              <h2 className='h5 mb-3'>Horarios y sesiones publicadas</h2>
              {!lista(evento.agendas).length ? (
                <p className='mb-0'>No hay horarios publicados en este momento.</p>
              ) : (
                lista(evento.agendas).map((agenda, indice) => (
                  <div className='ei-schedule' key={agenda.id}>
                    <div className='d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2'>
                      <strong>Horario {indice + 1}</strong>
                      <span className={'badge ' + (agenda.admiteInscripcion ? 'ei-status' : 'ei-status-neutral')}>
                        {agenda.admiteInscripcion ? 'Inscripciones abiertas' : 'Consulta fechas de inscripción'}
                      </span>
                    </div>
                    {agenda.inscripcionInicio && agenda.inscripcionFin && (
                      <p className='small text-body-secondary mb-2'>
                        Ventana de inscripción: {fecha(agenda.inscripcionInicio)} al {fecha(agenda.inscripcionFin)}
                      </p>
                    )}
                    <ul className='ei-journey-sessions'>
                      {lista(agenda.sesiones).map((sesion) => (
                        <li key={sesion.id}>
                          <div>
                            <strong>{fecha(sesion.fecha)}</strong>
                            <span>
                              {String(sesion.horaInicio || '').slice(0, 5)} – {String(sesion.horaFin || '').slice(0, 5)}
                            </span>
                            {sesion.sede?.nombre && (
                              <small>
                                {sesion.sede.nombre}
                                {sesion.sede.ubicacion ? ' · ' + sesion.sede.ubicacion : ''}
                              </small>
                            )}
                          </div>
                          <span className={'badge ' + (sesion.estado === 'CANCELADO' ? 'ei-status-danger' : 'ei-status')}>
                            {ESTADO_SESION[sesion.estado] || sesion.estado}
                          </span>
                        </li>
                      ))}
                    </ul>
                  </div>
                ))
              )}
            </div>
          </section>
        </>
      )}
    </main>
  )
}

export function ListaCatalogoPublico({ embebido = false }) {
  const identidad = obtenerIdentidad()
  const participa = puedeParticipar(identidad)
  const [nombre, setNombre] = useState('')
  const [fechaInicio, setFechaInicio] = useState('')
  const [fechaFin, setFechaFin] = useState('')
  const [orden, setOrden] = useState('fecha_asc')
  const [rapido, setRapido] = useState('todos')
  const [soloAbiertos, setSoloAbiertos] = useState(false)
  const [page, setPage] = useState(0)
  const size = embebido ? 6 : 9

  const rangoInvalido = Boolean(fechaInicio && fechaFin && fechaInicio > fechaFin)
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
    orden,
    ...(nombre.trim() ? { nombre: nombre.trim() } : {}),
    ...(fechaInicio ? { fechaInicio } : {}),
    ...(fechaFin ? { fechaFin } : {}),
  }).toString()

  const consulta = useConsulta('eventos', rangoInvalido ? null : '/api/publico/eventos?' + params)
  const pagina = consulta.datos
  const eventosBase = lista(pagina?.contenido)
  const eventos = soloAbiertos
    ? eventosBase.filter((evento) => lista(evento.agendas).some((agenda) => agenda.admiteInscripcion))
    : eventosBase
  const total = Number(pagina?.total || 0)
  const totalPaginas = Math.max(1, Math.ceil(total / size))

  function aplicarRangoRapido(tipo) {
    const hoy = momentoLocal().fecha
    setRapido(tipo)
    setPage(0)
    if (tipo === 'todos') {
      setFechaInicio('')
      setFechaFin('')
      setSoloAbiertos(false)
    } else if (tipo === 'hoy') {
      setFechaInicio(hoy)
      setFechaFin(hoy)
    } else if (tipo === 'semana') {
      setFechaInicio(hoy)
      setFechaFin(sumarDiasIso(hoy, 7))
    } else if (tipo === 'mes') {
      setFechaInicio(hoy)
      setFechaFin(sumarDiasIso(hoy, 30))
    }
  }

  function limpiar() {
    setNombre('')
    setFechaInicio('')
    setFechaFin('')
    setOrden('fecha_asc')
    setRapido('todos')
    setSoloAbiertos(false)
    setPage(0)
  }

  return (
    <section aria-label='Eventos presentes y futuros'>
      <div className='card ei-pub-filter-card mb-4'>
        <div className='card-body'>
          <div className='ei-personal-tabs mb-3' role='group' aria-label='Filtros rápidos'>
            {[
              ['todos', 'Todos'],
              ['hoy', 'Hoy'],
              ['semana', 'Próximos 7 días'],
              ['mes', 'Próximos 30 días'],
            ].map(([clave, texto]) => (
              <button
                key={clave}
                type='button'
                className={'btn btn-sm ' + (rapido === clave && !soloAbiertos ? 'btn-primary' : 'btn-outline-primary')}
                aria-pressed={rapido === clave && !soloAbiertos}
                onClick={() => aplicarRangoRapido(clave)}
              >
                {texto}
              </button>
            ))}
            <button
              type='button'
              className={'btn btn-sm ' + (soloAbiertos ? 'btn-primary' : 'btn-outline-primary')}
              aria-pressed={soloAbiertos}
              onClick={() => {
                setSoloAbiertos((prev) => !prev)
                setPage(0)
              }}
            >
              <i className='bi bi-check-circle me-1' aria-hidden='true' />
              Con inscripción abierta
            </button>
          </div>

          <div className='row g-3 align-items-end'>
            <div className='col-md-4'>
              <label className='form-label' htmlFor='pub-nombre'>Buscar evento</label>
              <div className='input-group'>
                <span className='input-group-text' aria-hidden='true'><i className='bi bi-search' /></span>
                <input
                  id='pub-nombre'
                  type='search'
                  className='form-control'
                  maxLength='150'
                  placeholder='Nombre del evento…'
                  value={nombre}
                  onChange={(event) => { setNombre(event.target.value); setPage(0) }}
                />
              </div>
            </div>
            <div className='col-sm-6 col-md-2'>
              <label className='form-label' htmlFor='pub-desde'>Desde</label>
              <input
                id='pub-desde'
                type='date'
                className='form-control'
                value={fechaInicio}
                onChange={(event) => {
                  setFechaInicio(event.target.value)
                  setRapido('personalizado')
                  setPage(0)
                }}
              />
            </div>
            <div className='col-sm-6 col-md-2'>
              <label className='form-label' htmlFor='pub-hasta'>Hasta</label>
              <input
                id='pub-hasta'
                type='date'
                className='form-control'
                value={fechaFin}
                onChange={(event) => {
                  setFechaFin(event.target.value)
                  setRapido('personalizado')
                  setPage(0)
                }}
              />
            </div>
            <div className='col-sm-8 col-md-2'>
              <label className='form-label' htmlFor='pub-orden'>Ordenar</label>
              <select
                id='pub-orden'
                className='form-select'
                value={orden}
                onChange={(event) => { setOrden(event.target.value); setPage(0) }}
              >
                <option value='fecha_asc'>Próximos primero</option>
                <option value='fecha_desc'>Más lejanos primero</option>
                <option value='nombre_asc'>Nombre A–Z</option>
              </select>
            </div>
            <div className='col-sm-4 col-md-2'>
              <button type='button' className='btn btn-outline-secondary w-100' onClick={limpiar}>
                Limpiar
              </button>
            </div>
          </div>
        </div>
      </div>

      {rangoInvalido && (
        <p className='alert alert-warning' role='alert'>
          La fecha inicial no puede ser posterior a la fecha final.
        </p>
      )}
      {consulta.error && <p className='alert alert-danger' role='alert'>{consulta.error}</p>}

      {consulta.cargando ? (
        <p role='status'>Cargando eventos…</p>
      ) : !eventos.length && !consulta.error && !rangoInvalido ? (
        <section className='card ei-pub-empty-card'>
          <div className='card-body text-center py-5'>
            <i className='bi bi-calendar-x fs-1 text-secondary' aria-hidden='true' />
            <h2 className='h5 mt-3'>No hay eventos disponibles con estos filtros</h2>
            <p className='text-body-secondary mb-3'>
              Prueba ajustando las fechas o limpia los filtros para ver todos los eventos presentes y futuros.
            </p>
            <button type='button' className='btn btn-outline-primary' onClick={limpiar}>
              Mostrar todos los eventos
            </button>
          </div>
        </section>
      ) : (
        <>
          <div className='ei-pub-grid'>
            {eventos.map((evento) => {
              const agendas = lista(evento.agendas)
              const abierta = agendas.some((agenda) => agenda.admiteInscripcion)
              const totalSesiones = agendas.reduce((acc, agenda) => acc + lista(agenda.sesiones).length, 0)
              return (
                <article className='card ei-pub-card' key={evento.id}>
                  <div className='ei-pub-card-top'>
                    <span className='ei-pub-category'>{evento.categoria || 'Comunidad ITCH'}</span>
                    <span className={'badge ' + (abierta ? 'ei-status' : 'ei-status-neutral')}>
                      {abierta ? 'Inscripción abierta' : 'Próximamente'}
                    </span>
                  </div>
                  <div className='card-body'>
                    <h2 className='h5 ei-pub-title'>{evento.titulo}</h2>
                    {evento.descripcion && (
                      <p className='ei-pub-desc text-body-secondary'>{evento.descripcion}</p>
                    )}
                    <div className='ei-pub-meta'>
                      <span>
                        <i className='bi bi-geo-alt' aria-hidden='true' />
                        {evento.sede?.nombre || 'Sede por confirmar'}
                      </span>
                      {evento.proximaSesion && (
                        <span>
                          <i className='bi bi-calendar-event' aria-hidden='true' />
                          {fecha(evento.proximaSesion)}
                        </span>
                      )}
                      {totalSesiones > 0 && (
                        <span>
                          <i className='bi bi-clock' aria-hidden='true' />
                          {totalSesiones === 1 ? '1 sesión' : `${totalSesiones} sesiones`}
                        </span>
                      )}
                    </div>
                  </div>
                  <footer className='card-footer ei-pub-card-footer'>
                    <Link className='btn btn-outline-primary btn-sm' to={'/catalogo/' + evento.id}>
                      Ver detalle
                    </Link>
                    {participa && abierta && (
                      <Link className='btn btn-primary btn-sm' to={'/inscripciones?eventoId=' + evento.id}>
                        {puede(identidad, 'solicitudParticipacion') ? 'Solicitar lugar' : 'Inscribirme'}
                      </Link>
                    )}
                  </footer>
                </article>
              )
            })}
          </div>

          {totalPaginas > 1 && (
            <nav className='ei-pagination mt-4' aria-label='Páginas de eventos'>
              <span>Página {page + 1} de {totalPaginas} · {total} eventos</span>
              <div className='ei-actions'>
                <button className='btn btn-outline-secondary' disabled={page <= 0} onClick={() => setPage(page - 1)}>
                  Anterior
                </button>
                <button className='btn btn-outline-secondary' disabled={page + 1 >= totalPaginas} onClick={() => setPage(page + 1)}>
                  Siguiente
                </button>
              </div>
            </nav>
          )}
        </>
      )}
    </section>
  )
}

export default function CatalogoPublicoComponente() {
  const { id } = useParams()
  const identidad = obtenerIdentidad()
  const sesionActiva = Boolean(identidad?.usuarioId)
  if (id) return <DetalleCatalogoPublico id={id} />
  return (
    <main className='ei-main'>
      <Cabecera
        seccion={sesionActiva ? 'Eventos · Cartelera institucional' : 'Cartelera pública · Sin inicio de sesión'}
        titulo='Eventos presentes y futuros'
        descripcion='Explora los eventos publicados del Instituto Tecnológico de Chilpancingo, sus fechas, sedes y disponibilidad.'
      >
        <Link className='btn btn-outline-secondary' to='/'>Volver al inicio</Link>
      </Cabecera>
      <ListaCatalogoPublico />
    </main>
  )
}
