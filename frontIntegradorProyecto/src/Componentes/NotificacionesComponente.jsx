import { useState } from 'react';
import Cabecera from './comunes/CabeceraPagina';
import Tabla from './comunes/TablaDatos';
import Campos from './comunes/CamposFormulario';
import Panel from './comunes/PanelLateral';
import Confirmacion from './comunes/Confirmacion';
import useConsulta from './comunes/useConsulta';
import useParticipantes from './comunes/useParticipantes';
import { campo, lista, opciones, fecha } from './comunes/formatos';
import { useEventos } from './comunes/EventosStore';
import { obtenerIdentidad, tieneRol, obtenerMensajeError } from '../services/SesionService';
import { crearNotificacion, marcarNotificacionLeida, eliminarNotificacion } from '../services/NotificacionService';
export default function NotificacionesComponente() {
  const identidad = obtenerIdentidad(),
    admin = tieneRol('ROLE_ADMINISTRADOR'),
    staff = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR'),
    {
      eventos,
      gestiona
    } = useEventos();
  const [revision, setRevision] = useState(0),
    [noLeidas, setNoLeidas] = useState(false),
    [todas, setTodas] = useState(false),
    [form, setForm] = useState({}),
    [abierto, setAbierto] = useState(false),
    [detalle, setDetalle] = useState(null),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [baja, setBaja] = useState(null);
  const ruta = todas && admin ? '/api/notificaciones' + (noLeidas ? '/no-leidas' : '') : '/api/notificaciones/usuario/' + identidad.usuarioId + (noLeidas ? '/no-leidas' : '');
  const consulta = useConsulta('notificaciones', ruta, revision),
    tipos = useConsulta('notificaciones', abierto ? '/api/notificaciones/tipos' : null),
    usuarios = useConsulta('usuarios', abierto && admin ? '/api/usuarios' : null),
    participantes = useParticipantes(form.eventoId);
  async function accion(run, mensaje) {
    setBusy(true);
    setError('');
    try {
      const result = await run();
      setRevision(n => n + 1);
      setAviso(mensaje);
      return result;
    } catch (e) {
      setError(obtenerMensajeError(e));
      throw e;
    } finally {
      setBusy(false);
    }
  }
  async function crear(e) {
    e.preventDefault();
    try {
      const body = {
        titulo: form.titulo,
        mensaje: form.mensaje,
        usuarioId: Number(form.usuarioId),
        tipoNotificacionId: Number(form.tipoNotificacionId),
        ...(form.eventoId ? {
          eventoId: Number(form.eventoId)
        } : {})
      };
      await accion(() => crearNotificacion(body), 'Aviso registrado en el sistema.');
      setAbierto(false);
      setForm({});
    } catch {/* El mensaje ya está visible. */}
  }
  async function leer(row) {
    try {
      setDetalle(await accion(() => marcarNotificacionLeida(row.id), 'Aviso marcado como leído.'));
    } catch {/* El mensaje ya está visible. */}
  }
  async function eliminar() {
    try {
      await accion(() => eliminarNotificacion(baja.id), 'Aviso dado de baja.');
      setBaja(null);
      setDetalle(null);
    } catch {/* El mensaje ya está visible. */}
  }
  const destinatarios = admin ? lista(usuarios.datos).filter(r => r.estatus).map(r => ({
    valor: r.usuarioId,
    texto: [r.nombre, r.apellidos].join(' ')
  })) : [...new Set(participantes.filas.filter(r => r.estado === 'INSCRITO').map(r => r.estudianteId))].map(id => ({
    valor: id,
    texto: participantes.nombre(id)
  }));
  return <main className='ei-main'><Cabecera titulo='Notificaciones' descripcion='Consulta los avisos de tu cuenta.'>{staff && <button className='btn btn-primary' onClick={() => {
        setError('');
        setAbierto(true);
      }}>Nuevo aviso</button>}</Cabecera>
 <div className='ei-actions mb-3'><label className='form-check'><input className='form-check-input' type='checkbox' checked={noLeidas} onChange={e => setNoLeidas(e.target.checked)} />Solo no leídas</label>{admin && <label className='form-check'><input className='form-check-input' type='checkbox' checked={todas} onChange={e => setTodas(e.target.checked)} />Todas las cuentas</label>}<button className='btn btn-outline-secondary' onClick={() => setRevision(n => n + 1)}>Actualizar</button></div>
 {aviso && <p className='alert alert-info' role='status'>{aviso}</p>}{[consulta.error, error].filter(Boolean).map((e, i) => <p className='alert alert-danger' role='alert' key={i}>{e}</p>)}
 {consulta.cargando ? <p role='status'>Cargando avisos…</p> : <Tabla filas={lista(consulta.datos)} columnas={[{
      clave: 'titulo',
      titulo: 'Aviso'
    }, {
      clave: 'fechaEnvio',
      titulo: 'Fecha',
      render: r => fecha(r.fechaEnvio)
    }, {
      clave: 'leido',
      titulo: 'Lectura',
      render: r => r.leido ? 'Leído' : 'No leído'
    }]} acciones={row => <><button className='btn btn-sm btn-primary' onClick={() => {
        setDetalle(row);
      }}>Detalle</button>{!row.leido && <button className='btn btn-sm btn-outline-primary' disabled={busy} onClick={() => leer(row)}>Marcar leído</button>}<button className='btn btn-sm btn-outline-danger' onClick={() => {
        setError('');
        setBaja(row);
      }}>Dar de baja</button></>} />}
 <Panel open={abierto} title='Nuevo aviso' onClose={() => {
      if (!busy) setAbierto(false);
    }}><form onSubmit={crear}><fieldset disabled={busy} className='border-0 p-0'><Campos campos={[campo('eventoId', admin ? 'Evento (opcional)' : 'Evento a cargo', 'select', {
            requerido: !admin,
            opciones: opciones(eventos.filter(e => gestiona(e.id)))
          }), campo('usuarioId', 'Destinatario', 'select', {
            opciones: destinatarios
          }), campo('tipoNotificacionId', 'Tipo de aviso', 'select', {
            opciones: opciones(lista(tipos.datos))
          }), campo('titulo', 'Título', 'text', {
            maxLength: 150
          }), campo('mensaje', 'Mensaje', 'textarea')]} valor={form} onChange={v => setForm(v.eventoId !== form.eventoId ? {
            ...v,
            usuarioId: ''
          } : v)} />{[tipos.error, usuarios.error, participantes.error, error].filter(Boolean).map((e, i) => <p className='alert alert-danger mt-3' key={i}>{e}</p>)}<button className='btn btn-primary mt-3' disabled={tipos.cargando || !lista(tipos.datos).length}>Registrar aviso</button></fieldset></form></Panel>
 <Panel open={Boolean(detalle)} title={detalle?.titulo || 'Detalle de aviso'} onClose={() => setDetalle(null)}>{detalle && <><p className='ei-mensaje'>{detalle.mensaje}</p><p>{fecha(detalle.fechaEnvio)} · {detalle.leido ? 'Leído' : 'No leído'}</p><p className='text-body-secondary small'>Entrega únicamente dentro del sistema (el envío por correo electrónico está desactivado).{detalle.correoEstado && !['DESACTIVADO', 'NO_SOLICITADO'].includes(detalle.correoEstado) ? ' Historial de correo previo: ' + detalle.correoEstado + '.' : ''}</p></>}{error && <p className='alert alert-danger mt-3'>{error}</p>}</Panel>
 <Confirmacion abierto={Boolean(baja)} titulo='Dar de baja aviso' mensaje='El aviso dejará de mostrarse en la bandeja.' error={error} ocupado={busy} onCerrar={() => setBaja(null)} onConfirmar={eliminar} /></main>;
}
