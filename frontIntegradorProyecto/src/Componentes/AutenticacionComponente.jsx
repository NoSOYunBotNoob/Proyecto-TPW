import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { getAutenticacion, guardarAutenticacion, listAutenticaciones, resolverSolicitud, updateAutenticacion } from '../services/AutenticacionService';
import { listUsuarios } from '../services/UsuarioService';
import { obtenerMensajeError } from '../services/SesionService';

export default function AutenticacionComponente() {
  const [parametros] = useSearchParams();
  const [usuarioId, setUsuarioId] = useState(parametros.get('usuarioId') || '');
  const [usuarios, setUsuarios] = useState([]);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [confirmacion, setConfirmacion] = useState('');
  const [asignarOrganizador, setAsignarOrganizador] = useState(parametros.get('organizador') === '1');
  const [error, setError] = useState('');
  const [guardando, setGuardando] = useState(false);
  const [cargando, setCargando] = useState(true);
  const { id } = useParams();
  const navegar = useNavigate();
  const ubicacion = useLocation();

  useEffect(() => {
    let activo = true;
    const solicitud = id
      ? getAutenticacion(id).then(({ data }) => {
          if (activo) {
            setUsuarioId(String(data.usuarioId));
            setUsername(data.username);
          }
        })
      : Promise.all([listUsuarios(), listAutenticaciones()]).then(([personas, accesos]) => {
          if (activo) {
            setUsuarios(personas.data.filter((p) => p.estatus && !accesos.data.some((a) => a.usuarioId === p.usuarioId)));
          }
        });
    solicitud
      .catch((e) => {
        if (activo) setError(obtenerMensajeError(e, 'No fue posible cargar los datos.'));
      })
      .finally(() => {
        if (activo) setCargando(false);
      });
    return () => {
      activo = false;
    };
  }, [id]);

  const personaSeleccionada = usuarios.find((u) => String(u.usuarioId) === String(usuarioId));
  const esPersonaAdmin = personaSeleccionada?.tipoUsuario === 'ADMINISTRADOR';
  const puedeAsignarOrganizador = !id && !esPersonaAdmin;

  async function guardar(event) {
    event.preventDefault();
    if (guardando) return;
    setError('');
    if (password !== confirmacion) {
      setError('Las contraseñas no coinciden.');
      return;
    }
    if (!username.trim()) {
      setError('Escribe un nombre de usuario.');
      return;
    }
    setGuardando(true);
    try {
      const activarOrganizador = puedeAsignarOrganizador && asignarOrganizador;
      const datos = {
        usuarioId: Number(usuarioId),
        username: username.trim(),
        password,
        ...(!id ? { solicitaOrganizador: activarOrganizador } : {}),
      };
      const respuesta = await (id ? updateAutenticacion(id, datos) : guardarAutenticacion(datos));
      if (id) {
        navegar('/usuarios', { state: { mensaje: 'Acceso actualizado.' } });
        return;
      }

      if (activarOrganizador && respuesta?.data?.id) {
        try {
          await resolverSolicitud(respuesta.data.id, true);
          navegar('/usuarios', {
            state: {
              mensaje: 'Acceso creado, aprobado y con rol de organizador asignado directamente.',
            },
          });
          return;
        } catch (errOrg) {
          navegar('/usuarios', {
            state: {
              mensaje:
                'El acceso se creó y aprobó, pero no se pudo activar automáticamente el rol de organizador (' +
                obtenerMensajeError(errOrg, 'revisa la solicitud en la lista') +
                '). Puedes aprobarlo aquí mismo con un clic.',
            },
          });
          return;
        }
      }

      navegar('/usuarios', {
        state: {
          mensaje: 'Acceso creado y aprobado automáticamente. Sus roles se derivaron del tipo de usuario.',
        },
      });
    } catch (e) {
      setError(obtenerMensajeError(e, 'No fue posible guardar el acceso. La persona registrada se conserva; puedes volver a intentarlo aquí.'));
    } finally {
      setGuardando(false);
    }
  }

  return (
    <main className='ei-main vista-principal'>
      <div className='page-header'>
        <div>
          <p className='ei-eyebrow mb-1'>{id ? 'Administración de accesos' : 'Registro · Paso 2 de 2'}</p>
          <h1 className='h2'>{id ? 'Modificar acceso' : 'Crear acceso de usuario'}</h1>
          <p className='text-secondary'>
            {id
              ? 'Para guardar los cambios, escribe la contraseña de esta cuenta.'
              : 'Selecciona una persona registrada y crea sus credenciales. Al registrarlas como administrador, la cuenta queda aprobada automáticamente.'}
          </p>
        </div>
      </div>

      {ubicacion.state?.personaCreada && (
        <div className='alert alert-success' role='status'>
          Persona registrada correctamente. Completa su acceso a continuación. Si sales ahora, puedes continuar desde Usuarios → Crear acceso.
        </div>
      )}
      {error && <div className='alert alert-danger' role='alert'>{error}</div>}

      {cargando ? (
        <p role='status'>Cargando datos…</p>
      ) : (
        <form className='card' onSubmit={guardar}>
          <fieldset className='border-0 p-0 m-0' disabled={guardando}>
            <div className='card-body row g-3'>
              {!id && (
                <div className='col-12'>
                  <label className='form-label' htmlFor='acceso-persona'>Persona registrada</label>
                  <select
                    id='acceso-persona'
                    className='form-select'
                    value={usuarioId}
                    onChange={(e) => setUsuarioId(e.target.value)}
                    required
                  >
                    <option value=''>Selecciona un usuario sin acceso</option>
                    {usuarios.map((u) => (
                      <option key={u.usuarioId} value={u.usuarioId}>
                        {u.nombre} {u.apellidos} · {u.email} ({u.tipoUsuario})
                      </option>
                    ))}
                  </select>
                  {usuarios.length === 0 && (
                    <p className='text-secondary mt-2'>
                      No hay usuarios activos sin acceso. <Link to='/registrousuario'>Registrar una persona</Link>
                    </p>
                  )}
                </div>
              )}

              <div className='col-12'>
                <label className='form-label' htmlFor='acceso-username'>Nombre de usuario</label>
                <input
                  id='acceso-username'
                  autoComplete='off'
                  className='form-control'
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  maxLength='100'
                  required
                />
              </div>

              <div className='col-12 col-md-6'>
                <label className='form-label' htmlFor='acceso-password'>{id ? 'Contraseña para la cuenta' : 'Contraseña'}</label>
                <input
                  id='acceso-password'
                  type='password'
                  autoComplete='new-password'
                  className='form-control'
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  minLength='8'
                  maxLength='72'
                  required
                />
              </div>

              <div className='col-12 col-md-6'>
                <label className='form-label' htmlFor='acceso-confirmacion'>Confirmar contraseña</label>
                <input
                  id='acceso-confirmacion'
                  type='password'
                  autoComplete='new-password'
                  className='form-control'
                  value={confirmacion}
                  onChange={(e) => setConfirmacion(e.target.value)}
                  minLength='8'
                  maxLength='72'
                  required
                />
              </div>

              {puedeAsignarOrganizador && (
                <div className='col-12'>
                  <div className='form-check'>
                    <input
                      id='acceso-organizador'
                      className='form-check-input'
                      type='checkbox'
                      checked={asignarOrganizador}
                      onChange={(e) => setAsignarOrganizador(e.target.checked)}
                    />
                    <label className='form-check-label' htmlFor='acceso-organizador'>
                      Organizador
                    </label>
                  </div>
                </div>
              )}
            </div>

            <div className='card-footer ei-actions justify-content-end'>
              <Link className='btn btn-outline-secondary' to='/usuarios'>Volver a usuarios</Link>
              <button className='btn btn-primary' disabled={!id && !usuarios.length}>
                {guardando ? 'Guardando…' : id ? 'Guardar acceso' : 'Crear acceso'}
              </button>
            </div>
          </fieldset>
        </form>
      )}
    </main>
  );
}
