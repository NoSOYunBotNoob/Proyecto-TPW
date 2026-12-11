import { useEffect, useId, useState } from 'react'
import { Link, NavLink, useLocation } from 'react-router-dom'
import { esEstudianteParticipante, gruposNavegacion, navegacion, puede, puedeParticipar, ROLES } from '../config/permisos'
import EstadoMicroservicios from './comunes/EstadoMicroservicios'
const ETIQUETAS_PERMISOS = {
  ROLE_ADMINISTRADOR: 'Administrador',
  ROLE_ORGANIZADOR: 'Organizador',
  ROLE_ESTUDIANTE: 'Estudiante',
  ROLE_DOCENTE: 'Docente',
  ROLE_GENERAL_INVITADO: 'Invitado',
}

function obtenerPermisosCuenta(identidad) {
  const roles = Array.isArray(identidad?.roles) ? identidad.roles : []
  const visibles = roles
    .filter(rol => rol !== 'ROLE_USUARIO')
    .map(rol => ETIQUETAS_PERMISOS[rol] || rol.replace(/^ROLE_/, '').replace(/_/g, ' '))
  if (visibles.length > 0) return visibles
  if (roles.includes('ROLE_USUARIO')) {
    return [identidad?.aprobada === false ? 'En espera de aprobación' : 'Usuario']
  }
  return ['Sin permisos']
}

function obtenerIniciales(username) {
  const texto = (username || 'MC').trim()
  return texto.slice(0, 2).toUpperCase()
}

export default function NavbarComponente({ identidad, onLogout, cerrando, abierto = false, onCerrar }) {
  const { pathname } = useLocation()
  const prefix = useId()
  const [seleccion, setSeleccion] = useState(null)
  const opciones = navegacion.filter(item => puede(identidad, item.capacidad))
  const grupos = gruposNavegacion.map(grupo => ({ ...grupo, items: opciones.filter(item => grupo.rutas.includes(item.ruta)) })).filter(grupo => grupo.items.length)
  const activo = grupos.find(grupo => grupo.items.some(item => pathname === item.ruta || pathname.startsWith(item.ruta + '/')))?.id
  const grupoAbierto = seleccion?.ruta === pathname ? seleccion.grupo : activo
  const participante = esEstudianteParticipante(identidad) && puede(identidad, 'verInscripciones')
  const verCatalogoPublico = !identidad || puedeParticipar(identidad)
  const esAdmin = Boolean(identidad?.aprobada === true && identidad?.roles?.includes(ROLES.ADMINISTRADOR))
  const permisosCuenta = identidad ? obtenerPermisosCuenta(identidad) : []

  useEffect(() => {
    if (!abierto) return undefined
    const alPresionar = (event) => {
      if (event.key === 'Escape') onCerrar?.()
    }
    document.addEventListener('keydown', alPresionar)
    return () => document.removeEventListener('keydown', alPresionar)
  }, [abierto, onCerrar])

  function manejarClickNav() {
    onCerrar?.()
  }

  return <>
    <div className={'ei-sidebar-backdrop' + (abierto ? ' is-open' : '')} onClick={onCerrar} aria-hidden='true' />
    <aside className={'ei-sidebar' + (abierto ? ' is-open' : '')} aria-label='Navegación'>
      <div className='ei-sidebar-head'>
        <Link className='ei-brand' to='/' aria-label='EventoITCH · Ir al inicio' onClick={manejarClickNav}>evento<span className='ei-brand-accent'>itch</span><small>GESTIÓN DE EVENTOS</small></Link>
        <button type='button' className='ei-sidebar-close' aria-label='Cerrar menú de navegación' onClick={onCerrar}>
          <i className='bi bi-x-lg' aria-hidden='true' />
        </button>
      </div>
      <nav aria-label='Navegación principal'>
        {!participante && <NavLink className='ei-nav-item' to='/' end onClick={manejarClickNav}><i className='bi bi-house-door me-2' aria-hidden='true' />Inicio</NavLink>}
        {verCatalogoPublico && !participante && <NavLink className='ei-nav-item' to='/catalogo' onClick={manejarClickNav}><i className='bi bi-calendar-event me-2' aria-hidden='true' />Eventos</NavLink>}
        {participante && [['/inscripciones', 'Mi participación', 'person-check'], ['/catalogo', 'Eventos', 'calendar-event'], ['/eventos', 'Calendario', 'calendar3'], ['/perfil', 'Mi perfil', 'person-circle']].map(([ruta, texto, icono]) => <NavLink className='ei-nav-item' key={ruta} to={ruta} onClick={manejarClickNav}><i className={'bi bi-' + icono + ' me-2'} aria-hidden='true' />{texto}</NavLink>)}
        {!participante && grupos.map(grupo => <div className='ei-nav-group' key={grupo.id}>
          <button className={'ei-nav-heading' + (activo === grupo.id ? ' is-current' : '')} aria-expanded={grupoAbierto === grupo.id} aria-controls={prefix + grupo.id} onClick={() => setSeleccion({ ruta: pathname, grupo: grupoAbierto === grupo.id ? null : grupo.id })}>
            <span><i className={'bi bi-' + grupo.icono + ' me-2'} aria-hidden='true' />{grupo.texto}</span><i className={'bi bi-chevron-' + (grupoAbierto === grupo.id ? 'up' : 'down')} aria-hidden='true' />
          </button>
          <div id={prefix + grupo.id} hidden={grupoAbierto !== grupo.id} className='ei-nav-children'>
            {grupo.items.map(item => <NavLink className='ei-nav-item' key={item.ruta} to={item.ruta} onClick={manejarClickNav}>{item.texto}</NavLink>)}
          </div>
        </div>)}
      </nav>
      <footer>{identidad ? <>
        {esAdmin && <EstadoMicroservicios />}
        <div className='ei-sidebar-user-card'>
          <div className='ei-sidebar-user-head'>
            <span className='ei-sidebar-avatar' aria-hidden='true'>{obtenerIniciales(identidad.username)}</span>
            <div className='ei-sidebar-user-meta'>
              <p className='ei-sidebar-username text-break'>{identidad.username || 'Mi cuenta'}</p>
              {identidad.aprobada === false && <span className='ei-sidebar-pending'>Pendiente de aprobación</span>}
            </div>
          </div>
          <div className='ei-sidebar-perms' aria-label='Permisos de la cuenta'>
            {permisosCuenta.map(permiso => (
              <span className='ei-sidebar-perm-pill' key={permiso}>
                <i className='bi bi-shield-check' aria-hidden='true' />{permiso}
              </span>
            ))}
          </div>
          <button className='btn btn-sm btn-outline-light w-100 ei-sidebar-logout' disabled={cerrando} onClick={() => { manejarClickNav(); onLogout() }}>
            <i className='bi bi-box-arrow-right me-2' aria-hidden='true' />{cerrando ? 'Cerrando…' : 'Cerrar sesión'}
          </button>
        </div>
      </> : <><NavLink to='/login' onClick={manejarClickNav}>Iniciar sesión</NavLink><NavLink to='/registro' onClick={manejarClickNav}>Crear cuenta</NavLink></>}</footer>
    </aside>
  </>
}
