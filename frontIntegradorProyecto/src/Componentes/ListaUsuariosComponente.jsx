import { useEffect, useMemo, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Tabla from './comunes/TablaDatos';
import Panel from './comunes/PanelLateral';
import { deleteUsuario, listUsuarios } from '../services/UsuarioService';
import { aprobarCuenta, deleteAutenticacion, listAutenticaciones, resolverSolicitud } from '../services/AutenticacionService';
import { actualizarDescripcionRol } from '../services/RolService';
import { obtenerIdentidad, obtenerMensajeError } from '../services/SesionService';
import { fecha } from './comunes/formatos';

const CATALOGO_ROLES = [
  ['1', 'ADMINISTRADOR'],
  ['2', 'USUARIO'],
  ['3', 'ORGANIZADOR'],
  ['4', 'ESTUDIANTE'],
  ['5', 'DOCENTE'],
  ['6', 'GENERAL_INVITADO'],
];

const TIPOS_USUARIO = [
  { valor: '', texto: 'Todos los tipos' },
  { valor: 'ESTUDIANTE', texto: 'Estudiante' },
  { valor: 'ESTUDIANTE_ORGANIZADOR', texto: 'Estudiante organizador' },
  { valor: 'DOCENTE', texto: 'Docente' },
  { valor: 'DOCENTE_ORGANIZADOR', texto: 'Docente organizador' },
  { valor: 'GENERAL_INVITADO', texto: 'General / invitado' },
  { valor: 'ADMINISTRADOR', texto: 'Administrador' },
];

const ETIQUETA_TIPO = {
  ESTUDIANTE: 'Estudiante',
  ESTUDIANTE_ORGANIZADOR: 'Estudiante organizador',
  DOCENTE: 'Docente',
  DOCENTE_ORGANIZADOR: 'Docente organizador',
  GENERAL_INVITADO: 'General / invitado',
  ADMINISTRADOR: 'Administrador',
};

const ETIQUETA_SOLICITUD = {
  SIN_SOLICITUD: 'Sin solicitud',
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
};

function formatearRol(rol) {
  return String(rol || '').replace(/^ROLE_/, '').replace(/_/g, ' ');
}

export default function ListaUsuariosComponente() {
  const ubicacion = useLocation();
  const identidadActual = obtenerIdentidad();
  const [usuarios, setUsuarios] = useState([]);
  const [accesos, setAccesos] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [revision, setRevision] = useState(0);
  const [filtroRapido, setFiltroRapido] = useState('activos');
  const [busqueda, setBusqueda] = useState('');
  const [tipoFiltro, setTipoFiltro] = useState('');
  const [target, setTarget] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [aviso, setAviso] = useState(() => ubicacion.state?.mensaje || '');
  const [rol, setRol] = useState('1');
  const [descripcion, setDescripcion] = useState('');

  useEffect(() => {
    let activo = true;
    Promise.allSettled([listUsuarios(), listAutenticaciones()]).then(([personas, cuentas]) => {
      if (!activo) return;
      const errores = [];
      if (personas.status === 'fulfilled') {
        setUsuarios(Array.isArray(personas.value.data) ? personas.value.data : []);
      } else {
        errores.push(obtenerMensajeError(personas.reason, 'No fue posible cargar los usuarios.'));
      }
      if (cuentas.status === 'fulfilled') {
        setAccesos(Array.isArray(cuentas.value.data) ? cuentas.value.data : []);
      } else {
        setAccesos(null);
        errores.push('No se pudieron consultar los accesos. ' + obtenerMensajeError(cuentas.reason, 'Intenta de nuevo.'));
      }
      setError(errores.join(' '));
      setCargando(false);
    });
    return () => {
      activo = false;
    };
  }, [revision]);

  function recargar() {
    setCargando(true);
    setRevision((n) => n + 1);
  }

  const registros = useMemo(() => {
    const mapaAccesos = new Map((accesos || []).map((cuenta) => [String(cuenta.usuarioId), cuenta]));
    const combinados = usuarios.map((usuario) => ({
      id: 'u-' + usuario.usuarioId,
      usuario,
      acceso: mapaAccesos.get(String(usuario.usuarioId)) || null,
    }));
    if (accesos) {
      const idsUsuarios = new Set(usuarios.map((u) => String(u.usuarioId)));
      for (const cuenta of accesos) {
        if (!idsUsuarios.has(String(cuenta.usuarioId))) {
          combinados.push({
            id: 'a-' + cuenta.id,
            usuario: {
              usuarioId: cuenta.usuarioId,
              nombre: 'Persona #' + cuenta.usuarioId,
              apellidos: '',
              email: '',
              telefono: '',
              estatus: false,
              tipoUsuario: '',
            },
            acceso: cuenta,
          });
        }
      }
    }
    return combinados;
  }, [usuarios, accesos]);

  const conteos = useMemo(() => {
    let activos = 0;
    let solicitudAcceso = 0;
    let solicitudOrganizador = 0;
    let sinAcceso = 0;
    let inactivos = 0;
    for (const item of registros) {
      const esActivo = Boolean(item.usuario.estatus);
      if (esActivo) {
        activos += 1;
        if (item.acceso && !item.acceso.aprobada) solicitudAcceso += 1;
        if (item.acceso?.solicitudOrganizador === 'PENDIENTE') solicitudOrganizador += 1;
        if (accesos !== null && !item.acceso) sinAcceso += 1;
      } else {
        inactivos += 1;
      }
    }
    return {
      activos,
      solicitud_acceso: solicitudAcceso,
      solicitud_organizador: solicitudOrganizador,
      sin_acceso: sinAcceso,
      inactivos,
      todos: registros.length,
    };
  }, [registros, accesos]);

  const visibles = useMemo(() => {
    const texto = busqueda.trim().toLocaleLowerCase('es');
    return registros.filter(({ usuario, acceso }) => {
      const esActivo = Boolean(usuario.estatus);
      if (filtroRapido === 'activos' && !esActivo) return false;
      if (filtroRapido === 'solicitud_acceso' && !(esActivo && acceso && !acceso.aprobada)) return false;
      if (filtroRapido === 'solicitud_organizador' && !(esActivo && acceso?.solicitudOrganizador === 'PENDIENTE')) return false;
      if (filtroRapido === 'sin_acceso' && !(esActivo && accesos !== null && !acceso)) return false;
      if (filtroRapido === 'inactivos' && esActivo) return false;
      if (tipoFiltro && usuario.tipoUsuario !== tipoFiltro) return false;
      if (!texto) return true;
      const campoBusqueda = [
        usuario.usuarioId,
        usuario.nombre,
        usuario.apellidos,
        usuario.email,
        usuario.telefono,
        usuario.tipoUsuario,
        acceso?.username,
        ...(acceso?.roles || []),
      ]
        .filter(Boolean)
        .join(' ')
        .toLocaleLowerCase('es');
      return campoBusqueda.includes(texto);
    });
  }, [registros, accesos, filtroRapido, tipoFiltro, busqueda]);

  async function confirmarDecision() {
    if (!target || busy) return;
    setBusy(true);
    setError('');
    setAviso('');
    try {
      if (target.accion === 'baja_usuario') {
        await deleteUsuario(target.usuario.usuarioId);
        setAviso('Usuario dado de baja. Su cuenta quedó inactiva y sus sesiones fueron revocadas.');
      } else if (target.accion === 'baja_acceso') {
        await deleteAutenticacion(target.acceso.id);
        setAviso('Acceso eliminado correctamente.');
      } else if (target.accion === 'cuenta') {
        await aprobarCuenta(target.acceso.id, target.aprobada);
        setAviso(target.aprobada ? 'Cuenta aprobada correctamente.' : 'Aprobación retirada y sesiones revocadas.');
      } else if (target.accion === 'solicitud') {
        await resolverSolicitud(target.acceso.id, target.aprobada);
        setAviso(target.aprobada ? 'Solicitud de organizador aprobada.' : 'Solicitud de organizador rechazada.');
      }
      setTarget(null);
      recargar();
    } catch (e) {
      setError(obtenerMensajeError(e, 'No fue posible completar la operación.'));
    } finally {
      setBusy(false);
    }
  }

  async function guardarDescripcion(event) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    setAviso('');
    try {
      await actualizarDescripcionRol(rol, descripcion);
      setAviso('Descripción actualizada. El ID, nombre y permisos del rol se conservan.');
      setDescripcion('');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }

  const filtrosRapidos = [
    { id: 'activos', etiqueta: 'Usuarios activos', cuenta: conteos.activos },
    { id: 'solicitud_acceso', etiqueta: 'Solicitud de acceso', cuenta: conteos.solicitud_acceso },
    { id: 'solicitud_organizador', etiqueta: 'Solicitud de organizador', cuenta: conteos.solicitud_organizador },
    { id: 'sin_acceso', etiqueta: 'Sin acceso', cuenta: conteos.sin_acceso },
    { id: 'inactivos', etiqueta: 'Inactivos', cuenta: conteos.inactivos },
    { id: 'todos', etiqueta: 'Todos', cuenta: conteos.todos },
  ];

  const columnas = [
    {
      clave: 'persona',
      titulo: 'Persona',
      render: ({ usuario }) => (
        <div>
          <span className='fw-semibold'>{[usuario.nombre, usuario.apellidos].filter(Boolean).join(' ')}</span>
          <small className='d-block text-secondary'>
            #{usuario.usuarioId} · {ETIQUETA_TIPO[usuario.tipoUsuario] || usuario.tipoUsuario || 'Sin tipo'}
          </small>
          <span className={(usuario.estatus ? 'estado-activo' : 'estado-inactivo') + ' mt-1'}>
            {usuario.estatus ? 'Activo' : 'Inactivo'}
          </span>
        </div>
      ),
    },
    {
      clave: 'contacto',
      titulo: 'Contacto',
      render: ({ usuario }) => (
        <div>
          <span>{usuario.email || 'Sin correo'}</span>
          <small className='d-block text-secondary'>{usuario.telefono || 'Sin teléfono'}</small>
        </div>
      ),
    },
    {
      clave: 'acceso',
      titulo: 'Cuenta y acceso',
      render: ({ acceso }) => {
        if (accesos === null) return <span className='text-secondary'>No disponible</span>;
        if (!acceso) return <span className='badge ei-status-neutral'>Sin acceso</span>;
        return (
          <div>
            <span className='fw-semibold'>@{acceso.username}</span>
            <div className='mt-1'>
              <span className={'badge ' + (acceso.aprobada ? 'ei-status' : 'ei-status-warning')}>
                {acceso.aprobada ? 'Aprobada' : 'Pendiente de aprobación'}
              </span>
            </div>
            <small className='d-block text-secondary mt-1'>
              {(acceso.roles || []).map(formatearRol).join(', ') || 'Sin roles'}
            </small>
          </div>
        );
      },
    },
    {
      clave: 'ultimoAcceso',
      titulo: 'Último acceso',
      render: ({ acceso }) => {
        if (accesos === null || !acceso) return <span className='text-secondary'>—</span>;
        if (!acceso.ultimoAcceso) return <span className='text-secondary'>Sin ingresos</span>;
        return <span className='text-nowrap'>{fecha(acceso.ultimoAcceso)}</span>;
      },
    },
    {
      clave: 'organizador',
      titulo: 'Solicitud de organizador',
      render: ({ acceso }) => {
        if (accesos === null) return <span className='text-secondary'>—</span>;
        if (!acceso) return <span className='text-secondary'>—</span>;
        const estado = acceso.solicitudOrganizador || 'SIN_SOLICITUD';
        const clase =
          estado === 'PENDIENTE'
            ? 'ei-status-warning'
            : estado === 'APROBADA'
              ? 'ei-status'
              : estado === 'RECHAZADA'
                ? 'ei-status-danger'
                : 'ei-status-neutral';
        return <span className={'badge ' + clase}>{ETIQUETA_SOLICITUD[estado] || estado}</span>;
      },
    },
  ];

  return (
    <main className='ei-main vista-principal'>
      <Cabecera
        seccion='Comunidad · Gestión unificada'
        titulo='Usuarios y accesos'
        descripcion='Administra personas, credenciales, aprobaciones de cuenta y solicitudes de organizador desde un solo lugar.'
      >
        <div className='ei-actions'>
          <Link className='btn btn-primary' to='/registrousuario'>
            <i className='bi bi-person-plus me-2' aria-hidden='true' />
            Registrar persona
          </Link>
          <Link className='btn btn-outline-primary' to='/registroautenticacion'>
            <i className='bi bi-shield-plus me-2' aria-hidden='true' />
            Crear acceso
          </Link>
        </div>
      </Cabecera>

      {aviso && <div className='alert alert-success' role='status'>{aviso}</div>}
      {error && !target && <div className='alert alert-danger' role='alert'>{error}</div>}

      <section className='card ei-filter-panel mb-4' aria-label='Filtros rápidos de usuarios y accesos'>
        <div className='card-body'>
          <div className='ei-personal-tabs mb-3' role='group' aria-label='Filtros rápidos'>
            {filtrosRapidos.map((item) => (
              <button
                key={item.id}
                type='button'
                className={'btn ' + (filtroRapido === item.id ? 'btn-primary' : 'btn-outline-primary')}
                aria-pressed={filtroRapido === item.id}
                onClick={() => setFiltroRapido(item.id)}
              >
                {item.etiqueta}
                <span className={'badge ms-2 ' + (filtroRapido === item.id ? 'text-bg-light' : 'ei-status-neutral')}>
                  {item.cuenta}
                </span>
              </button>
            ))}
          </div>

          <div className='row g-3 align-items-end'>
            <div className='col-md-6'>
              <label className='form-label' htmlFor='buscar-usuario-acceso'>
                Buscar por nombre, usuario, correo, rol o ID
              </label>
              <input
                id='buscar-usuario-acceso'
                type='search'
                className='form-control'
                value={busqueda}
                onChange={(event) => setBusqueda(event.target.value)}
                placeholder='Buscar persona o cuenta…'
              />
            </div>
            <div className='col-md-4'>
              <label className='form-label' htmlFor='filtro-tipo-usuario'>Tipo de perfil</label>
              <select
                id='filtro-tipo-usuario'
                className='form-select'
                value={tipoFiltro}
                onChange={(event) => setTipoFiltro(event.target.value)}
              >
                {TIPOS_USUARIO.map((item) => (
                  <option key={item.valor} value={item.valor}>{item.texto}</option>
                ))}
              </select>
            </div>
            <div className='col-md-2'>
              <button
                type='button'
                className='btn btn-outline-secondary w-100'
                disabled={cargando}
                onClick={recargar}
              >
                Actualizar
              </button>
            </div>
          </div>
        </div>
      </section>

      {cargando ? (
        <p className='ei-empty' role='status'>Cargando usuarios y accesos…</p>
      ) : (
        <Tabla
          key={filtroRapido + '|' + tipoFiltro + '|' + busqueda}
          filas={visibles}
          columnas={columnas}
          vacio='No hay usuarios ni cuentas que coincidan con los filtros seleccionados.'
          acciones={({ usuario, acceso }) => {
            const esMismoAdmin = Number(identidadActual.usuarioId) === Number(usuario.usuarioId);
            return (
              <>
                <Link className='btn btn-outline-primary btn-sm' to={'/editusuario/' + usuario.usuarioId}>
                  Editar
                </Link>

                {accesos !== null && !acceso && usuario.estatus && (
                  <Link
                    className='btn btn-primary btn-sm'
                    to={'/registroautenticacion?usuarioId=' + usuario.usuarioId}
                  >
                    Crear acceso
                  </Link>
                )}

                {acceso && (
                  <>
                    <Link className='btn btn-outline-primary btn-sm' to={'/editautenticacion/' + acceso.id}>
                      Credenciales
                    </Link>

                    {usuario.estatus && (
                      <button
                        type='button'
                        className={'btn btn-sm ' + (acceso.aprobada ? 'btn-outline-secondary' : 'btn-primary')}
                        onClick={() => {
                          setError('');
                          setTarget({
                            usuario,
                            acceso,
                            accion: 'cuenta',
                            aprobada: !acceso.aprobada,
                          });
                        }}
                      >
                        {acceso.aprobada ? 'Retirar aprobación' : 'Aprobar cuenta'}
                      </button>
                    )}

                    {acceso.solicitudOrganizador === 'PENDIENTE' && usuario.estatus && (
                      <>
                        <button
                          type='button'
                          className='btn btn-sm btn-primary'
                          disabled={!acceso.aprobada}
                          title={!acceso.aprobada ? 'Primero aprueba la cuenta' : undefined}
                          onClick={() => {
                            setError('');
                            setTarget({
                              usuario,
                              acceso,
                              accion: 'solicitud',
                              aprobada: true,
                            });
                          }}
                        >
                          Aprobar organizador
                        </button>
                        <button
                          type='button'
                          className='btn btn-sm btn-outline-danger'
                          onClick={() => {
                            setError('');
                            setTarget({
                              usuario,
                              acceso,
                              accion: 'solicitud',
                              aprobada: false,
                            });
                          }}
                        >
                          Rechazar solicitud
                        </button>
                      </>
                    )}

                    <button
                      type='button'
                      className='btn btn-outline-danger btn-sm'
                      disabled={esMismoAdmin}
                      title={esMismoAdmin ? 'No puedes eliminar tu propio acceso activo' : undefined}
                      onClick={() => {
                        setError('');
                        setTarget({
                          usuario,
                          acceso,
                          accion: 'baja_acceso',
                        });
                      }}
                    >
                      Eliminar acceso
                    </button>
                  </>
                )}

                {usuario.estatus && (
                  <button
                    type='button'
                    className='btn btn-outline-danger btn-sm'
                    disabled={esMismoAdmin}
                    title={esMismoAdmin ? 'No puedes dar de baja tu propia cuenta' : undefined}
                    onClick={() => {
                      setError('');
                      setTarget({
                        usuario,
                        acceso,
                        accion: 'baja_usuario',
                      });
                    }}
                  >
                    Dar de baja
                  </button>
                )}
              </>
            );
          }}
        />
      )}

      <Panel
        open={Boolean(target)}
        title='Confirmar decisión administrativa'
        onClose={() => { if (!busy) setTarget(null); }}
      >
        {target && (
          <>
            <p className='mb-2'>
              <strong>Persona:</strong> {[target.usuario.nombre, target.usuario.apellidos].filter(Boolean).join(' ')}
              {target.acceso ? ' (@' + target.acceso.username + ')' : ''}
            </p>
            <p>
              {target.accion === 'baja_usuario'
                ? 'La persona pasará a estado inactivo y se suspenderán sus sesiones activas. No se eliminará su historial.'
                : target.accion === 'baja_acceso'
                  ? 'Se eliminarán las credenciales de acceso y se revocarán sus sesiones activas. La persona se conservará.'
                  : target.accion === 'cuenta'
                    ? target.aprobada
                      ? 'Se aprobará la cuenta y recibirá los roles de su perfil sin aprobar automáticamente una solicitud de organizador.'
                      : 'Se retirará la aprobación de la cuenta y se cerrarán sus sesiones. Su tipo de usuario se conservará.'
                    : target.aprobada
                      ? 'Se aprobará la solicitud para organizar eventos.'
                      : 'Se rechazará la solicitud para organizar, sin retirar la aprobación de la cuenta.'}
            </p>
            {error && <p className='alert alert-danger' role='alert'>{error}</p>}
            <div className='ei-actions mt-3'>
              <button
                type='button'
                className={
                  ['baja_usuario', 'baja_acceso'].includes(target.accion) || (target.accion === 'solicitud' && !target.aprobada)
                    ? 'btn btn-danger'
                    : 'btn btn-primary'
                }
                disabled={busy}
                onClick={confirmarDecision}
              >
                {busy ? 'Procesando…' : 'Confirmar'}
              </button>
              <button type='button' className='btn btn-outline-secondary' disabled={busy} onClick={() => setTarget(null)}>
                Volver
              </button>
            </div>
          </>
        )}
      </Panel>

      <details className='card mt-4'>
        <summary className='card-header'>Descripciones del catálogo fijo de roles</summary>
        <div className='card-body'>
          <form onSubmit={guardarDescripcion}>
            <label className='form-label' htmlFor='rol-descripcion'>Rol</label>
            <select
              id='rol-descripcion'
              className='form-select mb-3'
              value={rol}
              onChange={(event) => setRol(event.target.value)}
            >
              {CATALOGO_ROLES.map(([id, nombreRol]) => (
                <option key={id} value={id}>{nombreRol}</option>
              ))}
            </select>
            <label className='form-label' htmlFor='descripcion-rol'>Nueva descripción</label>
            <textarea
              id='descripcion-rol'
              className='form-control'
              maxLength='255'
              required
              value={descripcion}
              onChange={(event) => setDescripcion(event.target.value)}
            />
            <button className='btn btn-outline-primary mt-3' disabled={busy}>
              Actualizar descripción
            </button>
          </form>
        </div>
      </details>
    </main>
  );
}
