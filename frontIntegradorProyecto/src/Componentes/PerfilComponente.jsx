import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { getMiAutenticacion, updateMiAutenticacion, solicitarOrganizador } from '../services/AutenticacionService';
import { eliminarFoto, getFoto, getMiPerfil, guardarFoto } from '../services/UsuarioService';
import { obtenerMensajeError, tieneRol, restaurarSesion } from '../services/SesionService';
import { fecha } from './comunes/formatos';

const PERFIL_INSTITUCIONAL = {
  ESTUDIANTE: 'Estudiante',
  ESTUDIANTE_ORGANIZADOR: 'Estudiante y organizador de eventos',
  DOCENTE: 'Docente',
  DOCENTE_ORGANIZADOR: 'Docente y organizador de eventos',
  GENERAL_INVITADO: 'Invitado externo',
  ADMINISTRADOR: 'Administrador institucional',
};

const PERMISOS_NATURALES = {
  ROLE_ADMINISTRADOR: 'Administración general',
  ROLE_ORGANIZADOR: 'Organización de eventos',
  ROLE_ESTUDIANTE: 'Participación estudiantil',
  ROLE_DOCENTE: 'Participación docente',
  ROLE_GENERAL_INVITADO: 'Participación como invitado',
};

const ESTADO_SOLICITUD_NATURAL = {
  SIN_SOLICITUD: {
    texto: 'No solicitada',
    detalle: 'Puedes solicitar autorización para crear y coordinar eventos en la plataforma.',
    clase: 'ei-status-neutral',
  },
  PENDIENTE: {
    texto: 'En revisión por administración',
    detalle: 'Tu solicitud está siendo evaluada de forma independiente por un administrador.',
    clase: 'ei-status-warning',
  },
  APROBADA: {
    texto: 'Autorizado para organizar',
    detalle: 'Tu cuenta cuenta con permisos habilitados para gestionar y coordinar eventos.',
    clase: 'ei-status',
  },
  RECHAZADA: {
    texto: 'No aprobada',
    detalle: 'Tu solicitud anterior no fue aprobada. Si lo requieres, puedes enviar una nueva solicitud.',
    clase: 'ei-status-danger',
  },
};

function obtenerPerfilNatural(tipoUsuario, solicitudOrganizador) {
  if (tipoUsuario === 'GENERAL_INVITADO' && solicitudOrganizador === 'APROBADA') {
    return 'Invitado y organizador de eventos';
  }
  return PERFIL_INSTITUCIONAL[tipoUsuario] || 'Miembro de la comunidad';
}

function obtenerPermisosNaturales(roles, aprobada) {
  const listaRoles = Array.isArray(roles) ? roles : [];
  const especificos = listaRoles
    .filter((rol) => rol !== 'ROLE_USUARIO')
    .map((rol) => PERMISOS_NATURALES[rol] || rol.replace(/^ROLE_/, '').replace(/_/g, ' '));
  if (especificos.length > 0) return especificos;
  if (listaRoles.includes('ROLE_USUARIO')) {
    return [aprobada === false ? 'Acceso básico (en espera de aprobación)' : 'Miembro registrado'];
  }
  return ['Sin permisos asignados'];
}

export default function PerfilComponente() {
  const [perfil, setPerfil] = useState(null);
  const [cuenta, setCuenta] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');
  const [credenciales, setCredenciales] = useState({
    username: '',
    passwordActual: '',
    passwordNueva: '',
    confirmacion: '',
  });
  const [guardando, setGuardando] = useState(false);
  const [foto, setFoto] = useState(null);
  const [urlFoto, setUrlFoto] = useState('');
  const [versionFoto, setVersionFoto] = useState(0);
  const [guardandoFoto, setGuardandoFoto] = useState(false);
  const archivo = useRef(null);

  useEffect(() => {
    let activo = true;
    Promise.allSettled([getMiPerfil(), getMiAutenticacion()]).then(([persona, acceso]) => {
      if (!activo) return;
      const errores = [];
      if (persona.status === 'fulfilled') setPerfil(persona.value.data);
      else errores.push(obtenerMensajeError(persona.reason, 'No fue posible cargar tu información.'));
      if (acceso.status === 'fulfilled') {
        setCuenta(acceso.value.data);
        setCredenciales((actual) => ({
          ...actual,
          username: acceso.value.data.username,
        }));
      } else {
        errores.push(obtenerMensajeError(acceso.reason, 'No fue posible cargar tus credenciales.'));
      }
      setError(errores.join(' '));
      setCargando(false);
    });
    return () => {
      activo = false;
    };
  }, []);

  useEffect(() => {
    let activo = true;
    let url;
    if (perfil?.urlFotografia) {
      getFoto(perfil.usuarioId)
        .then((respuesta) => {
          if (activo) {
            url = URL.createObjectURL(respuesta.data);
            setUrlFoto(url);
          }
        })
        .catch((e) => {
          if (activo) setError(obtenerMensajeError(e, 'No fue posible cargar la fotografía.'));
        });
    }
    return () => {
      activo = false;
      if (url) URL.revokeObjectURL(url);
    };
  }, [perfil, versionFoto]);

  async function guardarCredenciales(event) {
    event.preventDefault();
    if (guardando) return;
    setError('');
    setMensaje('');
    const username = credenciales.username.trim();
    if (!username) {
      setError('Escribe tu nombre de usuario.');
      return;
    }
    if (!credenciales.passwordActual.trim()) {
      setError('Escribe tu contraseña actual.');
      return;
    }
    if (!credenciales.passwordNueva.trim()) {
      setError('Escribe tu nueva contraseña.');
      return;
    }
    if (credenciales.passwordNueva.length < 8 || credenciales.passwordNueva.length > 72) {
      setError('La nueva contraseña debe contener entre 8 y 72 caracteres.');
      return;
    }
    if (new TextEncoder().encode(credenciales.passwordNueva).length > 72) {
      setError('La nueva contraseña excede el límite de 72 bytes UTF-8.');
      return;
    }
    if (!credenciales.confirmacion.trim()) {
      setError('Confirma tu nueva contraseña.');
      return;
    }
    if (credenciales.passwordNueva !== credenciales.confirmacion) {
      setError('La confirmación no coincide con la nueva contraseña.');
      return;
    }
    setGuardando(true);
    try {
      const respuesta = await updateMiAutenticacion({
        username,
        passwordActual: credenciales.passwordActual,
        passwordNueva: credenciales.passwordNueva,
      });
      setCuenta(respuesta.data);
      setCredenciales({
        username: respuesta.data.username,
        passwordActual: '',
        passwordNueva: '',
        confirmacion: '',
      });
      setMensaje('Credenciales actualizadas. Si se revocó la sesión, vuelve a iniciar sesión con los nuevos datos.');
      await restaurarSesion();
    } catch (e) {
      setError(obtenerMensajeError(e, 'No fue posible actualizar las credenciales.'));
    } finally {
      setGuardando(false);
    }
  }

  async function cambiarFoto(borrar = false) {
    if (guardandoFoto || (!borrar && !foto)) return;
    setError('');
    setMensaje('');
    if (!borrar && (!['image/jpeg', 'image/png', 'image/gif'].includes(foto.type) || foto.size > 5 * 1024 * 1024)) {
      setError('Elige una imagen JPG, PNG o GIF de hasta 5 MB.');
      return;
    }
    setGuardandoFoto(true);
    try {
      if (borrar) await eliminarFoto(perfil.usuarioId);
      else await guardarFoto(perfil.usuarioId, foto);
      setUrlFoto('');
      setPerfil((await getMiPerfil()).data);
      setVersionFoto((actual) => actual + 1);
      setFoto(null);
      if (archivo.current) archivo.current.value = '';
      setMensaje(borrar ? 'Fotografía eliminada.' : 'Fotografía actualizada.');
    } catch (e) {
      setError(obtenerMensajeError(e, 'No fue posible actualizar la fotografía.'));
    } finally {
      setGuardandoFoto(false);
    }
  }

  async function pedirOrganizador() {
    setGuardando(true);
    setError('');
    setMensaje('');
    try {
      const { data } = await solicitarOrganizador();
      setCuenta(data);
      setMensaje('Solicitud registrada. La aprobación de cuenta y la de organizador se resuelven por separado.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setGuardando(false);
    }
  }

  function actualizar(event) {
    setCredenciales((actual) => ({
      ...actual,
      [event.target.name]: event.target.value,
    }));
  }

  const esAdmin = tieneRol('ROLE_ADMINISTRADOR');
  const nombreCompleto = perfil ? [perfil.nombre, perfil.apellidos].filter(Boolean).join(' ') : 'Mi perfil';
  const iniciales = perfil ? `${perfil.nombre?.charAt(0) || ''}${perfil.apellidos?.charAt(0) || ''}`.toUpperCase() : 'EI';
  const perfilNatural = perfil ? obtenerPerfilNatural(perfil.tipoUsuario, cuenta?.solicitudOrganizador) : '';
  const permisosNaturales = obtenerPermisosNaturales(cuenta?.roles, cuenta?.aprobada);
  const estadoSolicitud = ESTADO_SOLICITUD_NATURAL[cuenta?.solicitudOrganizador || 'SIN_SOLICITUD'] || ESTADO_SOLICITUD_NATURAL.SIN_SOLICITUD;

  return (
    <main className='ei-main vista-principal ei-profile-page'>
      <div className='page-header'>
        <div>
          <p className='ei-eyebrow mb-1'>Cuenta institucional</p>
          <h1 className='h2 mb-1'>Mi perfil</h1>
          <p className='text-secondary mb-0'>Consulta tu ficha institucional, permisos y configuración de seguridad.</p>
        </div>
      </div>

      {error && <div className='alert alert-danger' role='alert'>{error}</div>}
      {mensaje && <div className='alert alert-success' role='status'>{mensaje}</div>}
      {cargando && <p role='status'>Cargando tu perfil…</p>}

      {perfil && (
        <section className='ei-profile-banner mb-4' aria-label='Resumen de cuenta'>
          <div className='ei-profile-identity'>
            {urlFoto ? (
              <img className='ei-profile-avatar-img' src={urlFoto} alt={`Fotografía de ${nombreCompleto}`} />
            ) : (
              <div className='ei-profile-avatar-fallback' aria-hidden='true'>{iniciales}</div>
            )}
            <div className='min-w-0'>
              <div className='d-flex flex-wrap align-items-center gap-2 mb-1'>
                <h2 className='h3 mb-0 text-white'>{nombreCompleto}</h2>
                <span className={'ei-profile-status-pill ' + (perfil.estatus ? 'is-active' : 'is-inactive')}>
                  {perfil.estatus ? 'Cuenta activa' : 'Cuenta inactiva'}
                </span>
                {cuenta && (
                  <span className={'ei-profile-status-pill ' + (cuenta.aprobada ? 'is-approved' : 'is-pending')}>
                    {cuenta.aprobada ? 'Verificada' : 'Pendiente de aprobación'}
                  </span>
                )}
              </div>
              <p className='ei-profile-subtitle mb-2'>{perfilNatural}</p>
              <div className='ei-profile-meta'>
                <span><i className='bi bi-envelope me-1' aria-hidden='true' />{perfil.email}</span>
                {cuenta?.username && <span><i className='bi bi-person-badge me-1' aria-hidden='true' />@{cuenta.username}</span>}
                {perfil.telefono && <span><i className='bi bi-telephone me-1' aria-hidden='true' />{perfil.telefono}</span>}
              </div>
            </div>
          </div>
          {esAdmin && (
            <Link className='btn btn-light btn-sm flex-shrink-0' to={`/editusuario/${perfil.usuarioId}`}>
              <i className='bi bi-pencil-square me-2' aria-hidden='true' />
              Editar ficha
            </Link>
          )}
        </section>
      )}

      <div className='row g-4'>
        {perfil && (
          <div className='col-12 col-xl-6 d-flex flex-column gap-4'>
            <section className='card ei-profile-card'>
              <div className='card-header ei-profile-card-header'>
                <div>
                  <h2 className='h5 mb-0'>Información institucional</h2>
                  <p className='text-secondary small mb-0'>Datos registrados en la comunidad EventoITCH</p>
                </div>
              </div>
              <div className='card-body'>
                <dl className='ei-profile-grid'>
                  <div>
                    <dt>Nombre completo</dt>
                    <dd>{nombreCompleto}</dd>
                  </div>
                  <div>
                    <dt>Perfil institucional</dt>
                    <dd>{perfilNatural}</dd>
                  </div>
                  <div>
                    <dt>Correo electrónico</dt>
                    <dd className='text-break'>{perfil.email}</dd>
                  </div>
                  <div>
                    <dt>Teléfono</dt>
                    <dd>{perfil.telefono || 'Sin registrar'}</dd>
                  </div>
                  <div>
                    <dt>Estado de aprobación</dt>
                    <dd>
                      {cuenta ? (
                        <span className={'badge ' + (cuenta.aprobada ? 'ei-status' : 'ei-status-warning')}>
                          {cuenta.aprobada ? 'Cuenta aprobada' : 'Pendiente de aprobación'}
                        </span>
                      ) : 'Sin información'}
                    </dd>
                  </div>
                  {cuenta?.ultimoAcceso && (
                    <div>
                      <dt>Último acceso</dt>
                      <dd>{fecha(cuenta.ultimoAcceso)}</dd>
                    </div>
                  )}
                </dl>

                <div className='ei-profile-permissions mt-4 pt-3 border-top'>
                  <span className='ei-profile-section-label'>Permisos y alcance</span>
                  <div className='d-flex flex-wrap gap-2 mt-2'>
                    {permisosNaturales.map((permiso) => (
                      <span key={permiso} className='ei-permission-pill'>
                        <i className='bi bi-check2-circle me-1' aria-hidden='true' />
                        {permiso}
                      </span>
                    ))}
                  </div>
                </div>

                {!esAdmin && (
                  <p className='text-secondary small mt-3 mb-0'>
                    <i className='bi bi-info-circle me-1' aria-hidden='true' />
                    Si necesitas actualizar tus datos personales o institucionales, comunícate con la administración.
                  </p>
                )}
              </div>
            </section>

            <section className='card ei-profile-card'>
              <div className='card-header ei-profile-card-header'>
                <div>
                  <h2 className='h5 mb-0'>Fotografía de perfil</h2>
                  <p className='text-secondary small mb-0'>Formatos admitidos: JPG, PNG o GIF · Máximo 5 MB</p>
                </div>
              </div>
              <div className='card-body'>
                <label className='form-label' htmlFor='foto'>Seleccionar imagen</label>
                <input
                  ref={archivo}
                  id='foto'
                  type='file'
                  accept='image/jpeg,image/png,image/gif'
                  className='form-control mb-3'
                  disabled={guardandoFoto}
                  onChange={(e) => setFoto(e.target.files[0] || null)}
                />
                <div className='ei-actions'>
                  <button
                    type='button'
                    className='btn btn-primary'
                    disabled={!foto || guardandoFoto}
                    onClick={() => cambiarFoto()}
                  >
                    {guardandoFoto ? 'Procesando…' : 'Guardar fotografía'}
                  </button>
                  {perfil.urlFotografia && (
                    <button
                      type='button'
                      className='btn btn-outline-danger'
                      disabled={guardandoFoto}
                      onClick={() => cambiarFoto(true)}
                    >
                      Eliminar fotografía
                    </button>
                  )}
                </div>
              </div>
            </section>
          </div>
        )}

        {cuenta && (
          <div className='col-12 col-xl-6 d-flex flex-column gap-4'>
            {!esAdmin && (
              <section className='card ei-profile-card'>
                <div className='card-header ei-profile-card-header'>
                  <div>
                    <h2 className='h5 mb-0'>Organización de eventos</h2>
                    <p className='text-secondary small mb-0'>Autorización independiente para coordinar actividades</p>
                  </div>
                  <span className={'badge ' + estadoSolicitud.clase}>{estadoSolicitud.texto}</span>
                </div>
                <div className='card-body'>
                  <p className='text-secondary mb-3'>{estadoSolicitud.detalle}</p>
                  {!['APROBADA', 'PENDIENTE'].includes(cuenta.solicitudOrganizador) && (
                    <button
                      type='button'
                      className='btn btn-outline-primary'
                      disabled={guardando}
                      onClick={pedirOrganizador}
                    >
                      <i className='bi bi-calendar-plus me-2' aria-hidden='true' />
                      Solicitar permisos de organizador
                    </button>
                  )}
                </div>
              </section>
            )}

            <section className='card ei-profile-card'>
              <div className='card-header ei-profile-card-header'>
                <div>
                  <h2 className='h5 mb-0'>Seguridad y credenciales</h2>
                  <p className='text-secondary small mb-0'>Confirma tu contraseña actual para aplicar cualquier cambio</p>
                </div>
              </div>
              <div className='card-body'>
                <form onSubmit={guardarCredenciales}>
                  <div className='mb-3'>
                    <label className='form-label' htmlFor='perfil-username'>Nombre de usuario</label>
                    <input
                      id='perfil-username'
                      name='username'
                      autoComplete='username'
                      className='form-control'
                      value={credenciales.username}
                      onChange={actualizar}
                      maxLength='100'
                      pattern='.*\S.*'
                      required
                    />
                  </div>
                  <div className='mb-3'>
                    <label className='form-label' htmlFor='passwordActual'>Contraseña actual</label>
                    <input
                      id='passwordActual'
                      name='passwordActual'
                      type='password'
                      autoComplete='current-password'
                      className='form-control'
                      value={credenciales.passwordActual}
                      onChange={actualizar}
                      minLength='8'
                      maxLength='72'
                      required
                    />
                  </div>
                  <div className='row g-3 mb-4'>
                    <div className='col-md-6'>
                      <label className='form-label' htmlFor='passwordNueva'>Nueva contraseña</label>
                      <input
                        id='passwordNueva'
                        name='passwordNueva'
                        type='password'
                        autoComplete='new-password'
                        className='form-control'
                        value={credenciales.passwordNueva}
                        onChange={actualizar}
                        minLength='8'
                        maxLength='72'
                        pattern='.*\S.*'
                        required
                      />
                    </div>
                    <div className='col-md-6'>
                      <label className='form-label' htmlFor='confirmacion'>Confirmar nueva contraseña</label>
                      <input
                        id='confirmacion'
                        name='confirmacion'
                        type='password'
                        autoComplete='new-password'
                        className='form-control'
                        value={credenciales.confirmacion}
                        onChange={actualizar}
                        minLength='8'
                        maxLength='72'
                        pattern='.*\S.*'
                        required
                      />
                    </div>
                  </div>
                  <button className='btn btn-primary' disabled={guardando}>
                    <i className='bi bi-shield-check me-2' aria-hidden='true' />
                    {guardando ? 'Guardando…' : 'Actualizar credenciales'}
                  </button>
                </form>
              </div>
            </section>
          </div>
        )}
      </div>
    </main>
  );
}
