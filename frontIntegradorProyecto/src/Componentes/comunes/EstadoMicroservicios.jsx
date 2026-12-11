import { useCallback, useEffect, useRef, useState } from 'react'
import http from '../../services/HttpClient'
import { obtenerMensajeError } from '../../services/SesionService'

const INTERVALO_MS = 30000

export default function EstadoMicroservicios() {
  const [abierto, setAbierto] = useState(false)
  const [datos, setDatos] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [posicion, setPosicion] = useState({ left: 16, bottom: 110, width: 270 })

  const contenedorRef = useRef(null)
  const triggerRef = useRef(null)
  const popoverRef = useRef(null)
  const consultaActivaRef = useRef(null)

  const actualizarPosicion = useCallback(() => {
    const el = triggerRef.current
    if (!el) return
    const rect = el.getBoundingClientRect()
    const width = Math.min(280, Math.max(220, window.innerWidth - 24))
    const left = Math.min(Math.max(12, rect.left), Math.max(12, window.innerWidth - width - 12))
    const bottom = Math.max(12, window.innerHeight - rect.top + 8)
    setPosicion({ left, bottom, width })
  }, [])

  const consultar = useCallback(async (silencioso = false) => {
    if (consultaActivaRef.current) consultaActivaRef.current.abort()
    const controller = new AbortController()
    consultaActivaRef.current = controller
    if (!silencioso) setCargando(true)
    try {
      const { data } = await http.get('/sistema/microservicios', { signal: controller.signal })
      setDatos(data)
      setError('')
    } catch (err) {
      if (err?.code === 'ERR_CANCELED') return
      setError(obtenerMensajeError(err, 'No fue posible consultar el estado en Eureka.'))
    } finally {
      if (consultaActivaRef.current === controller) {
        consultaActivaRef.current = null
        setCargando(false)
      }
    }
  }, [])

  useEffect(() => {
    consultar(false)
    const timer = setInterval(() => {
      if (document.visibilityState === 'visible') consultar(true)
    }, INTERVALO_MS)
    return () => {
      clearInterval(timer)
      consultaActivaRef.current?.abort()
    }
  }, [consultar])

  useEffect(() => {
    if (!abierto) return undefined
    actualizarPosicion()
    const alRedimensionar = () => actualizarPosicion()
    const alPresionar = event => {
      if (event.key === 'Escape') setAbierto(false)
    }
    const alClicFuera = event => {
      const target = event.target
      if (contenedorRef.current?.contains(target) || popoverRef.current?.contains(target)) return
      setAbierto(false)
    }
    window.addEventListener('resize', alRedimensionar)
    window.addEventListener('scroll', alRedimensionar, true)
    document.addEventListener('keydown', alPresionar)
    document.addEventListener('pointerdown', alClicFuera)
    return () => {
      window.removeEventListener('resize', alRedimensionar)
      window.removeEventListener('scroll', alRedimensionar, true)
      document.removeEventListener('keydown', alPresionar)
      document.removeEventListener('pointerdown', alClicFuera)
    }
  }, [abierto, actualizarPosicion])

  function alternarVentana() {
    const siguiente = !abierto
    setAbierto(siguiente)
    if (siguiente) {
      actualizarPosicion()
      consultar(Boolean(datos))
    }
  }

  const total = datos?.total ?? 0
  const activos = datos?.activos ?? 0
  const caidos = datos?.caidos ?? 0
  const eurekaOk = datos?.eurekaDisponible !== false

  let clasePunto = 'is-idle'
  let textoResumen = '…'
  if (error || (datos && !eurekaOk)) {
    clasePunto = 'is-down'
    textoResumen = error ? 'Error' : 'Sin Eureka'
  } else if (datos) {
    textoResumen = `${activos}/${total}`
    if (caidos === 0 && total > 0) clasePunto = 'is-up'
    else if (activos > 0) clasePunto = 'is-warn'
    else clasePunto = 'is-down'
  }

  const horaConsulta = datos?.consultadoEn
    ? new Date(datos.consultadoEn).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
    : ''

  return (
    <div className='ei-svc-widget' ref={contenedorRef}>
      <button
        ref={triggerRef}
        type='button'
        className='ei-svc-trigger'
        aria-expanded={abierto}
        aria-haspopup='dialog'
        aria-label='Estado de microservicios en Eureka'
        onClick={alternarVentana}
      >
        <span className='ei-svc-trigger-left'>
          <span className={'ei-svc-dot ' + clasePunto} aria-hidden='true' />
          <span>Microservicios</span>
        </span>
        <span className='ei-svc-trigger-right'>
          <span className='ei-svc-count'>{textoResumen}</span>
          <i className={'bi bi-chevron-' + (abierto ? 'down' : 'up')} aria-hidden='true' />
        </span>
      </button>

      {abierto && (
        <div
          ref={popoverRef}
          className='ei-svc-popover'
          role='dialog'
          aria-label='Estado de microservicios en Eureka'
          style={{ left: posicion.left, bottom: posicion.bottom, width: posicion.width }}
        >
          <div className='ei-svc-popover-header'>
            <div>
              <strong>Estado en Eureka</strong>
              <small>
                {error
                  ? 'Error de consulta'
                  : !datos
                    ? 'Consultando…'
                    : !eurekaOk
                      ? 'Sin conexión con Eureka'
                      : `${activos} activos · ${caidos} caídos`}
              </small>
            </div>
            <button
              type='button'
              className='ei-svc-refresh'
              onClick={() => consultar(false)}
              disabled={cargando}
              title='Actualizar estado'
              aria-label='Actualizar estado de microservicios'
            >
              <i className={'bi bi-arrow-clockwise' + (cargando ? ' ei-spin' : '')} aria-hidden='true' />
            </button>
          </div>

          <div className='ei-svc-popover-body'>
            {error && <p className='ei-svc-message'>{error}</p>}
            {!error && !datos && cargando && <p className='ei-svc-message'>Consultando Eureka…</p>}
            {!error && datos && !eurekaOk && datos.mensaje && (
              <p className='ei-svc-message is-alert'>{datos.mensaje}</p>
            )}
            {datos?.servicios?.length > 0 && (
              <ul className='ei-svc-list'>
                {datos.servicios.map(servicio => (
                  <li key={servicio.id} className='ei-svc-row'>
                    <span className='ei-svc-name'>
                      <span
                        className={'ei-svc-dot ' + (servicio.activo ? 'is-up' : 'is-down')}
                        aria-hidden='true'
                      />
                      <span>{servicio.nombre}</span>
                    </span>
                    <span className={'ei-svc-state ' + (servicio.activo ? 'is-up' : 'is-down')}>
                      {servicio.activo
                        ? (servicio.instanciasActivas > 1 ? `Activo (${servicio.instanciasActivas})` : 'Activo')
                        : 'Caído'}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </div>

          {horaConsulta && (
            <div className='ei-svc-popover-footer'>
              Actualizado a las {horaConsulta}
            </div>
          )}
        </div>
      )}
    </div>
  )
}
