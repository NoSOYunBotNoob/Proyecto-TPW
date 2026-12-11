import { lazy, Suspense, useCallback, useEffect, useState, useSyncExternalStore } from 'react'
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import './App.css'
import FooterComponente from './Componentes/FooterComponente'
import InicioComponente from './Componentes/InicioComponente'
import CatalogoPublicoComponente from './Componentes/CatalogoPublicoComponente'
import LoginComponente from './Componentes/LoginComponente'
import NavbarComponente from './Componentes/NavbarComponente'
import EstadoVista from './Componentes/comunes/EstadoVista'
import LimiteError from './Componentes/comunes/LimiteError'
import { EventosProvider } from './Componentes/comunes/EventosContext'
import { AccessProvider } from './Componentes/operacion/Access'
import { NamesProvider } from './Componentes/operacion/Names.jsx'
import { esEstudianteParticipante, puede } from './config/permisos'
import { cerrarSesion, guardarSesion, invalidarSesion, obtenerExpiracion, obtenerMensajeError,
  obtenerSesion, restaurarSesion, suscribirSesion } from './services/SesionService'
const CalendarioEventos = lazy(() => import('./Componentes/CalendarioEventosComponente'))
const DetalleEvento = lazy(() => import('./Componentes/DetalleEventoComponente'))
const Catalogo = lazy(() => import('./Componentes/CatalogoComponente'))
const Operacion = lazy(() => import('./Componentes/OperacionComponente'))
const Asistencia = lazy(() => import('./Componentes/AsistenciaComponente'))
const Constancias = lazy(() => import('./Componentes/ConstanciasComponente'))
const Notificaciones = lazy(() => import('./Componentes/NotificacionesComponente'))
const Perfil = lazy(() => import('./Componentes/PerfilComponente'))
const Usuarios = lazy(() => import('./Componentes/ListaUsuariosComponente'))
const Usuario = lazy(() => import('./Componentes/UsuarioComponente'))
const Acceso = lazy(() => import('./Componentes/AutenticacionComponente'))
const Reportes = lazy(() => import('./Componentes/ReportesComponente'))
const Registro = lazy(() => import('./Componentes/RegistroComponente'))
function AccesoProtegido({ identidad, capacidad }) {
  const ubicacion = useLocation()
  if (!identidad) return <Navigate to='/login' state={{ desde: ubicacion.pathname + ubicacion.search }} replace />
  if (!puede(identidad, capacidad)) return <EstadoVista error titulo='Acceso restringido' mensaje='Tu cuenta no tiene permiso para abrir esta sección.' />
  return <Outlet />
}
function CambioRuta({ onNavegar }) {
  const ubicacion = useLocation()
  useEffect(() => {
    onNavegar?.()
    document.getElementById('contenido')?.focus()
  }, [ubicacion.pathname, onNavegar])
  return null
}
function LimiteSeccion({ children }) {
  const { pathname } = useLocation()
  return <LimiteError key={pathname}>{children}</LimiteError>
}
function VistaParticipacion({ children }) {
  return esEstudianteParticipante(obtenerSesion().identidad) ? <Navigate to='/inscripciones' replace /> : children
}
export default function App() {
  const sesion = useSyncExternalStore(suscribirSesion, obtenerSesion)
  const [aviso, setAviso] = useState(''), [cerrando, setCerrando] = useState(false)
  const [menuAbierto, setMenuAbierto] = useState(false)
  const cerrarMenu = useCallback(() => setMenuAbierto(false), [])
  const identidad = sesion.identidad
  useEffect(() => { restaurarSesion() }, [])
  useEffect(() => {
    if (!identidad) return undefined
    let timer
    function revisar() {
      const restante = obtenerExpiracion() - Date.now()
      if (restante <= 0) invalidarSesion()
      else timer = setTimeout(revisar, Math.min(restante, 2147483647))
    }
    revisar()
    return () => clearTimeout(timer)
  }, [identidad])
  useEffect(() => {
    const canal = typeof BroadcastChannel === 'function' ? new BroadcastChannel('eventoitch_sesion') : null
    const comprobar = () => { if (document.visibilityState === 'visible') restaurarSesion() }
    if (canal) canal.onmessage = () => { invalidarSesion(); restaurarSesion() }
    document.addEventListener('visibilitychange', comprobar)
    return () => { canal?.close(); document.removeEventListener('visibilitychange', comprobar) }
  }, [])
  function comunicarCambio() {
    if (typeof BroadcastChannel === 'function') {
      const canal = new BroadcastChannel('eventoitch_sesion')
      canal.postMessage('cambio'); canal.close()
    }
  }
  async function salir() {
    setCerrando(true); setAviso('')
    try { setAviso(await cerrarSesion()); comunicarCambio() }
    catch (error) { setAviso(obtenerMensajeError(error, 'No fue posible cerrar la sesión. Intenta de nuevo.')) }
    finally { setCerrando(false) }
  }
  function ingresar(data) { guardarSesion(data); setAviso(''); comunicarCambio() }
  return <BrowserRouter><CambioRuta onNavegar={cerrarMenu} /><a className='ei-skip-link' href='#contenido'>Ir al contenido</a>
    <div className='ei-shell'>
      <NavbarComponente identidad={identidad} onLogout={salir} cerrando={cerrando} abierto={menuAbierto} onCerrar={cerrarMenu} />
      <div className='app-content'>
        <header className='ei-topbar ei-globalbar'>
          <div className='ei-globalbar-left'>
            <button type='button' className='ei-menu-toggle' aria-label='Abrir menú de navegación' aria-expanded={menuAbierto} onClick={() => setMenuAbierto(true)}>
              <i className='bi bi-list' aria-hidden='true' />
            </button>
            <span className='ei-globalbar-title-desktop'>Instituto Tecnológico de Chilpancingo</span>
            <span className='ei-globalbar-title-mobile'>evento<span className='ei-brand-accent-dark'>itch</span></span>
          </div>
          <span className='ei-globalbar-status'>{identidad?.aprobada === false ? 'Cuenta pendiente de aprobación' : identidad ? `@${identidad.username || 'Mi comunidad'}` : 'EventoITCH'}</span>
        </header>
        {aviso && <div className='alert alert-warning mx-3' role='alert'>{aviso}</div>}
        <div id='contenido' className='app-routes' tabIndex={-1}>
          {sesion.fase === 'cargando' ? <EstadoVista titulo='Comprobando tu sesión…' /> : sesion.fase === 'error' ?
            <EstadoVista error titulo='No se pudo comprobar tu sesión' mensaje={sesion.error} onReintentar={restaurarSesion} /> :
            <LimiteSeccion key={identidad?.usuarioId || 'sin-sesion'}><Suspense fallback={<EstadoVista titulo='Cargando sección…' />}>
              <EventosProvider key={identidad ? identidad.usuarioId + ':' + identidad.expiraEn : 'sin-sesion'}><AccessProvider><NamesProvider sessionKey={identidad ? identidad.usuarioId + ':' + identidad.expiraEn : ''}>
                <Routes>
                  <Route path='/' element={<InicioComponente sesionActiva={Boolean(identidad)} />} />
                  <Route path='/catalogo' element={<CatalogoPublicoComponente />} />
                  <Route path='/catalogo/:id' element={<CatalogoPublicoComponente />} />
                  <Route path='/login' element={identidad ? <Navigate to={esEstudianteParticipante(identidad) && puede(identidad, 'verInscripciones') ? '/inscripciones' : '/'} replace /> : <LoginComponente onLogin={ingresar} />} />
                  <Route path='/registro' element={identidad ? <Navigate to={esEstudianteParticipante(identidad) && puede(identidad, 'verInscripciones') ? '/inscripciones' : '/'} replace /> : <Registro />} />
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='perfil' />}><Route path='/perfil' element={<Perfil />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='usuarios' />}>
                    <Route path='/usuarios' element={<Usuarios />} /><Route path='/registrousuario' element={<Usuario />} /><Route path='/editusuario/:id' element={<Usuario />} />
                  </Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='accesos' />}>
                    <Route path='/autenticaciones' element={<Navigate to='/usuarios' replace />} /><Route path='/registroautenticacion' element={<Acceso />} /><Route path='/editautenticacion/:id' element={<Acceso />} />
                  </Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='reportes' />}><Route path='/reportes' element={<Reportes />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verEventos' />}><Route path='/eventos' element={<CalendarioEventos key='cal-eventos' vistaInicial='calendario' />} /><Route path='/eventos/:id' element={<DetalleEvento />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verCategorias' />}><Route path='/categorias' element={<Catalogo key='categorias' tipo='categorias' />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verEspacios' />}><Route path='/espacios' element={<Catalogo key='espacios' tipo='espacios' />} /><Route path='/tipos-espacio' element={<Catalogo key='tipos' tipo='tipos' />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verAgenda' />}><Route path='/agenda' element={<CalendarioEventos key='cal-agenda' vistaInicial='calendario' />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verInscripciones' />}><Route path='/inscripciones' element={<Operacion key='inscripciones' service='inscripciones' />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verQr' />}><Route path='/qr' element={<VistaParticipacion><Operacion key='qr' service='qr' /></VistaParticipacion>} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verAsistencia' />}><Route path='/asistencia' element={<VistaParticipacion><Asistencia /></VistaParticipacion>} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verConstancias' />}><Route path='/constancias' element={<VistaParticipacion><Constancias /></VistaParticipacion>} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verNotificaciones' />}><Route path='/notificaciones' element={<Notificaciones />} /></Route>
                  <Route element={<AccesoProtegido identidad={identidad} capacidad='verClima' />}><Route path='/clima' element={<CalendarioEventos key='cal-clima' vistaInicial='clima' />} /></Route>
                  <Route path='*' element={<EstadoVista error titulo='Página no encontrada' mensaje='Utiliza el menú para abrir una sección disponible.' />} />
                </Routes>
              </NamesProvider></AccessProvider></EventosProvider>
            </Suspense></LimiteSeccion>}
        </div><FooterComponente />
      </div>
    </div>
  </BrowserRouter>
}
