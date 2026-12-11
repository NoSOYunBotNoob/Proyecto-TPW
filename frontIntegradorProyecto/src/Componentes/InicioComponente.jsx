import { useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { ListaCatalogoPublico } from './CatalogoPublicoComponente';
import { obtenerIdentidad } from '../services/SesionService';
import { listUsuarios } from '../services/UsuarioService';
import { listAutenticaciones } from '../services/AutenticacionService';
import { esEstudianteParticipante, gruposNavegacion, navegacion, puede, puedeParticipar, ROLES } from '../config/permisos';

const ETIQUETAS_ROLES = {
  ROLE_ADMINISTRADOR: 'Administrador',
  ROLE_ORGANIZADOR: 'Organizador',
  ROLE_ESTUDIANTE: 'Estudiante',
  ROLE_DOCENTE: 'Docente',
  ROLE_GENERAL_INVITADO: 'Invitado',
};

const DESCRIPCION_RUTA = {
  '/eventos': 'Programación mensual, sesiones de agenda y clima.',
  '/inscripciones': 'Inscripciones, solicitudes de participación y cupos.',
  '/qr': 'Generación, lectura y validación de códigos QR.',
  '/asistencia': 'Registro y control de asistencias por evento.',
  '/constancias': 'Emisión y descarga de constancias en PDF.',
  '/notificaciones': 'Avisos del sistema y envíos por correo.',
  '/categorias': 'Clasificación y catálogo de categorías.',
  '/espacios': 'Aulas, auditorios y sedes disponibles.',
  '/tipos-espacio': 'Catálogo de tipos de espacio.',
  '/perfil': 'Ficha personal, fotografía y credenciales.',
  '/usuarios': 'Personas, cuentas, aprobaciones y organizadores.',
  '/reportes': 'Resumen estadístico y descargas en PDF.',
};

const DESCRIPCION_GRUPO = {
  actividades: 'Consulta fechas, sedes y evaluación climática.',
  participacion: 'Seguimiento completo de asistencia y constancias.',
  gestion: 'Administración de comunidad, espacios y métricas.',
  cuenta: 'Preferencias personales, avisos y seguridad.',
};

export default function InicioComponente({ sesionActiva }) {
  const identidad = obtenerIdentidad();
  const esAdmin = Boolean(sesionActiva && identidad?.aprobada === true && identidad?.roles?.includes(ROLES.ADMINISTRADOR));
  const [resumenAdmin, setResumenAdmin] = useState(null);

  useEffect(() => {
    if (!esAdmin) return undefined;
    let activo = true;
    Promise.allSettled([listUsuarios(), listAutenticaciones()]).then(([resUsuarios, resAccesos]) => {
      if (!activo) return;
      if (resUsuarios.status !== 'fulfilled' || resAccesos.status !== 'fulfilled') return;
      const personas = Array.isArray(resUsuarios.value.data) ? resUsuarios.value.data : [];
      const cuentas = Array.isArray(resAccesos.value.data) ? resAccesos.value.data : [];
      const mapaAccesos = new Map(cuentas.map((c) => [String(c.usuarioId), c]));
      let activos = 0;
      let porAprobar = 0;
      let organizadoresPendientes = 0;
      let sinAcceso = 0;
      for (const persona of personas) {
        if (!persona.estatus) continue;
        activos += 1;
        const cuenta = mapaAccesos.get(String(persona.usuarioId));
        if (!cuenta) sinAcceso += 1;
        else {
          if (!cuenta.aprobada) porAprobar += 1;
          if (cuenta.solicitudOrganizador === 'PENDIENTE') organizadoresPendientes += 1;
        }
      }
      setResumenAdmin({ activos, porAprobar, organizadoresPendientes, sinAcceso });
    });
    return () => { activo = false; };
  }, [esAdmin]);

  if (esEstudianteParticipante(identidad) && puede(identidad, 'verInscripciones')) {
    return <Navigate to='/inscripciones' replace />;
  }

  const opciones = navegacion.filter((item) => puede(sesionActiva ? identidad : null, item.capacidad));
  const participa = puedeParticipar(identidad);
  const grupos = gruposNavegacion
    .map((grupo) => ({ ...grupo, items: opciones.filter((item) => grupo.rutas.includes(item.ruta)) }))
    .filter((grupo) => grupo.items.length > 0);

  const rolesVisibles = (identidad?.roles || [])
    .filter((rol) => rol !== ROLES.USUARIO)
    .map((rol) => ETIQUETAS_ROLES[rol] || rol.replace(/^ROLE_/, '').replace(/_/g, ' '));

  const accesosRapidos = [
    ['/catalogo', 'Explorar eventos', 'calendar-event', null],
    ['/inscripciones', puede(identidad, 'solicitudParticipacion') ? 'Mis solicitudes y actividades' : 'Mis inscripciones', 'person-check', null],
    ['/qr', 'Registrar mi asistencia', 'qr-code', null],
    ['/constancias', 'Mis constancias', 'file-earmark-check', null],
  ].filter(([, , , capacidad]) => (capacidad ? puede(identidad, capacidad) : participa));

  return (
    <main className='ei-main vista-principal'>
      <section className='ei-home-hero' aria-label='Bienvenida'>
        <div className='ei-home-hero-copy'>
          <p className='ei-home-eyebrow'>Comunidad · Organización · Participación</p>
          <h1 className='ei-home-title'>
            {sesionActiva
              ? `Hola, ${identidad?.username || 'bienvenido a EventoITCH'}`
              : 'Bienvenido a EventoITCH'}
          </h1>
          <p className='ei-home-desc'>
            {sesionActiva
              ? esAdmin
                ? 'Panel central para coordinar personas, accesos, eventos y espacios del Instituto Tecnológico de Chilpancingo.'
                : 'Consulta la programación institucional, coordina actividades y da seguimiento a tu participación.'
              : 'Consulta eventos publicados y participa en las actividades académicas y culturales de nuestra comunidad.'}
          </p>
          {sesionActiva && rolesVisibles.length > 0 && (
            <div className='ei-home-role-row' aria-label='Roles activos'>
              {rolesVisibles.map((rol) => (
                <span className='ei-home-role-pill' key={rol}>
                  <i className='bi bi-shield-check' aria-hidden='true' />
                  {rol}
                </span>
              ))}
            </div>
          )}
        </div>
        <div className='ei-home-hero-actions'>
          {sesionActiva ? (
            <>
              {esAdmin && (
                <Link className='btn btn-light' to='/registrousuario'>
                  <i className='bi bi-person-plus me-2' aria-hidden='true' />
                  Registrar persona
                </Link>
              )}
              {puede(identidad, 'verEventos') && (
                <Link className='btn btn-light' to='/eventos'>
                  <i className='bi bi-calendar3 me-2' aria-hidden='true' />
                  Calendario
                </Link>
              )}
              <Link className='btn btn-outline-light' to='/perfil'>
                <i className='bi bi-person-circle me-2' aria-hidden='true' />
                Mi perfil
              </Link>
            </>
          ) : (
            <>
              <Link className='btn btn-light' to='/login'>Iniciar sesión</Link>
              <Link className='btn btn-outline-light' to='/registro'>Crear cuenta</Link>
            </>
          )}
        </div>
      </section>

      {sesionActiva && identidad?.aprobada === false && (
        <div className='alert alert-info mb-4' role='status'>
          Tu cuenta está pendiente de aprobación administrativa. Puedes consultar tu perfil y actualizar tus credenciales mientras se valida.
        </div>
      )}

      {esAdmin && resumenAdmin && (
        <section className='ei-home-alert-strip' aria-label='Resumen administrativo'>
          <Link className='ei-home-alert-card' to='/usuarios'>
            <div>
              <small>Usuarios activos</small>
              <strong>{resumenAdmin.activos}</strong>
            </div>
            <span className='ei-home-alert-icon' aria-hidden='true'><i className='bi bi-people' /></span>
          </Link>
          <Link className={'ei-home-alert-card' + (resumenAdmin.porAprobar > 0 ? ' is-warn' : '')} to='/usuarios'>
            <div>
              <small>Cuentas por aprobar</small>
              <strong>{resumenAdmin.porAprobar}</strong>
            </div>
            <span className='ei-home-alert-icon' aria-hidden='true'><i className='bi bi-person-check' /></span>
          </Link>
          <Link className={'ei-home-alert-card' + (resumenAdmin.organizadoresPendientes > 0 ? ' is-warn' : '')} to='/usuarios'>
            <div>
              <small>Solicitudes de organizador</small>
              <strong>{resumenAdmin.organizadoresPendientes}</strong>
            </div>
            <span className='ei-home-alert-icon' aria-hidden='true'><i className='bi bi-award' /></span>
          </Link>
          <Link className='ei-home-alert-card' to='/usuarios'>
            <div>
              <small>Personas sin acceso</small>
              <strong>{resumenAdmin.sinAcceso}</strong>
            </div>
            <span className='ei-home-alert-icon' aria-hidden='true'><i className='bi bi-key' /></span>
          </Link>
        </section>
      )}

      {accesosRapidos.length > 0 && (
        <section className='ei-actions mb-4' aria-label='Acciones frecuentes'>
          {accesosRapidos.map(([ruta, texto, icono]) => (
            <Link className='btn btn-primary' key={ruta} to={ruta}>
              <i className={'bi bi-' + icono + ' me-2'} aria-hidden='true' />
              {texto}
            </Link>
          ))}
        </section>
      )}

      {grupos.length > 0 && (
        <section className='row g-3 g-md-4' aria-label='Secciones disponibles'>
          {grupos.map((grupo) => (
            <div className='col-12 col-lg-6' key={grupo.id}>
              <article className='ei-home-section-card'>
                <div className='ei-home-section-head'>
                  <span className='ei-home-section-icon' aria-hidden='true'>
                    <i className={'bi bi-' + grupo.icono} />
                  </span>
                  <div>
                    <h2 className='h5 mb-0'>{grupo.texto}</h2>
                    {DESCRIPCION_GRUPO[grupo.id] && (
                      <small className='text-body-secondary'>{DESCRIPCION_GRUPO[grupo.id]}</small>
                    )}
                  </div>
                </div>
                <div className='ei-home-links'>
                  {grupo.items.map((item) => (
                    <Link className='ei-home-link-tile' key={item.ruta} to={item.ruta}>
                      <span className='ei-home-link-main'>
                        <i className={'bi bi-' + item.icono} aria-hidden='true' />
                        <span>
                          <strong>{item.texto}</strong>
                          {DESCRIPCION_RUTA[item.ruta] && <small>{DESCRIPCION_RUTA[item.ruta]}</small>}
                        </span>
                      </span>
                      <i className='bi bi-arrow-right ei-home-link-arrow' aria-hidden='true' />
                    </Link>
                  ))}
                </div>
              </article>
            </div>
          ))}
        </section>
      )}

      {!sesionActiva && (
        <>
          <section className='mt-4'>
            <div className='d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3'>
              <div>
                <h2 className='h4 mb-1'>Eventos presentes y futuros</h2>
                <p className='text-body-secondary mb-0'>Consulta eventos publicados sin necesidad de iniciar sesión.</p>
              </div>
              <Link className='btn btn-outline-primary' to='/catalogo'>Ver todos los eventos</Link>
            </div>
            <ListaCatalogoPublico embebido />
          </section>
          <section className='card mt-4'>
            <div className='card-body'>
              <h2 className='h4'>Tu comunidad, en un solo lugar</h2>
              <p>Inicia sesión para inscribirte o solicitar participación como estudiante, docente o invitado.</p>
              <p className='text-body-secondary mb-0'>
                ¿Aún no tienes cuenta? <Link to='/registro'>Crea tu cuenta aquí</Link>. Las cuentas nuevas comienzan pendientes de aprobación administrativa.
              </p>
            </div>
          </section>
        </>
      )}
    </main>
  );
}
