import { useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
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
import { guardarAsistencia, corregirAsistencia, eliminarAsistencia, resumenAsistencia } from '../services/AsistenciaService';
import ResumenAsistencia from './comunes/ResumenAsistencia';
export default function AsistenciaComponente() {
  const [params] = useSearchParams(),
    identidad = obtenerIdentidad(),
    {
      eventos,
      gestiona
    } = useEventos(),
    staff = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR');
  const [eventoId, setEventoId] = useState(params.get('eventoId') || ''),
    [revision, setRevision] = useState(0),
    [edit, setEdit] = useState(null),
    [abierto, setAbierto] = useState(false),
    [form, setForm] = useState({
      asistio: true
    }),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [baja, setBaja] = useState(null),
    [resumen, setResumen] = useState(null);
  const consultaPropia = !staff && !tieneRol('ROLE_DOCENTE');
  const rutaConsulta = eventoId
    ? consultaPropia
      ? '/api/asistencia/evento/' + eventoId + '/estudiante/' + identidad.usuarioId
      : '/api/asistencia/evento/' + eventoId
    : '/api/asistencia';
  const consulta = useConsulta('asistencia', rutaConsulta, revision),
    participantes = useParticipantes(eventoId);
  const inscripcion = participantes.filas.find(r => String(r.id) === String(form.inscripcionId)),
    historica = useConsulta('inscripciones', edit ? '/api/inscripciones/historial/' + edit.idInscripcion : null);
  const agendaId = inscripcion?.agendaId || historica.datos?.agendaId,
    sesiones = useConsulta('agenda', agendaId ? '/api/agenda/' + agendaId + '/sesiones' : null);
  function abrir(row) {
    setEdit(row);
    setForm(row ? {
      ...row,
      asistio: Boolean(row.asistio),
      fechaHoraEntrada: row.fechaHoraEntrada || ''
    } : {
      asistio: true
    });
    setError('');
    setAbierto(true);
  }
  async function guardar(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      let body;
      if (edit) {
        body = {
          asistio: form.asistio,
          fechaHoraEntrada: form.fechaHoraEntrada || null,
          motivoCorreccion: form.motivoCorreccion,
          ...(!edit.sesionId ? {
            sesionId: Number(form.sesionId)
          } : {})
        };
      } else {
        const sesion = lista(sesiones.datos).find(s => String(s.id) === String(form.sesionId));
        if (!inscripcion || !sesion) throw Error('Selecciona inscripción y sesión.');
        body = {
          idInscripcion: inscripcion.id,
          idEvento: Number(eventoId),
          idEstudiante: inscripcion.estudianteId,
          sesionId: sesion.id,
          fechaHoraEntrada: form.fechaHoraEntrada || null,
          metodoValidacion: 'MANUAL',
          asistio: form.asistio
        };
      }
      await (edit ? corregirAsistencia(edit.id, body) : guardarAsistencia(body));
      setAbierto(false);
      setRevision(n => n + 1);
      setAviso('Asistencia guardada.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  async function eliminar() {
    setBusy(true);
    setError('');
    try {
      await eliminarAsistencia(baja.id);
      setBaja(null);
      setRevision(n => n + 1);
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  async function consultarResumen() {
    setError('');
    try {
      setResumen(await resumenAsistencia(eventoId, identidad.usuarioId));
    } catch (e) {
      setError(obtenerMensajeError(e));
    }
  }
  const campos = [...(!edit ? [campo('inscripcionId', 'Participante inscrito', 'select', {
    opciones: participantes.filas.filter(r => r.estado === 'INSCRITO').map(r => ({
      valor: r.id,
      texto: participantes.nombre(r.estudianteId) + ' · inscripción #' + r.id
    }))
  })] : []), ...(!edit || !edit.sesionId ? [campo('sesionId', 'Sesión', 'select', {
    opciones: lista(sesiones.datos).filter(s => edit || s.estadoDisponibilidad === 'RESERVADO').map(s => ({
      valor: s.id,
      texto: s.fecha + ' · ' + s.horaInicio + ' – ' + s.horaFin
    }))
  })] : []), campo('asistio', 'Asistió', 'checkbox', {
    requerido: false
  }), campo('fechaHoraEntrada', 'Hora de entrada (opcional)', 'datetime-local', {
    requerido: false
  }), ...(edit ? [campo('motivoCorreccion', 'Motivo de corrección', 'textarea', {
    maxLength: 500
  })] : [])];
  return <main className='ei-main'><Cabecera titulo={staff ? 'Asistencia de participantes' : 'Mi asistencia'} descripcion={staff ? 'Consulta la asistencia de los participantes, registra asistencias manuales por sesión y corrige registros cuando sea necesario.' : 'Revisa tus entradas y el avance de tus actividades.'}>{staff && eventoId && gestiona(eventoId) && <button className='btn btn-primary' onClick={() => abrir(null)}>Registro manual</button>}{tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ESTUDIANTE', 'ROLE_DOCENTE', 'ROLE_GENERAL_INVITADO', 'ROLE_ORGANIZADOR') && <Link className='btn btn-outline-primary' to='/qr'>{staff ? 'Control de asistencia QR' : 'Registrar mi asistencia'}</Link>}</Cabecera>
 <div className='card mb-3'><div className='card-body'><Campos campos={[campo('eventoId', 'Evento', 'select', {
          requerido: false,
          opciones: opciones(eventos)
        })]} valor={{
          eventoId
        }} onChange={v => {
          setEventoId(v.eventoId);
          setResumen(null);
        }} />{eventoId && tieneRol('ROLE_ESTUDIANTE', 'ROLE_DOCENTE', 'ROLE_GENERAL_INVITADO') && !tieneRol('ROLE_ADMINISTRADOR') && <button className='btn btn-outline-primary mt-3' onClick={consultarResumen}>Mi resumen de asistencia</button>}</div></div>
 {aviso && <p className='alert alert-success'>{aviso}</p>}{[consulta.error, error].filter(Boolean).map((e, i) => <p className='alert alert-danger' role='alert' key={i}>{e}</p>)}{resumen && <ResumenAsistencia resumen={{
      totalSesiones: resumen.totalSesiones,
      sesionesAsistidas: resumen.sesionesAsistidas,
      porcentaje: resumen.porcentaje,
      cumple: resumen.cumple,
      registrosPorRevisar: resumen.registrosPorRevisar
    }} />}
 {consulta.cargando ? <p role='status'>Cargando asistencia…</p> : <Tabla filas={lista(consulta.datos)} columnas={[{
      clave: 'idEvento',
      titulo: 'Evento',
      render: r => eventos.find(e => e.id === r.idEvento)?.titulo || 'Evento #' + r.idEvento
    }, {
      clave: 'idEstudiante',
      titulo: 'Participante',
      render: r => participantes.nombre(r.idEstudiante)
    }, {
      clave: 'fechaHoraEntrada',
      titulo: 'Entrada',
      render: r => r.fechaHoraEntrada ? fecha(r.fechaHoraEntrada) : r.fechaAsistencia ? fecha(r.fechaAsistencia) + ' (sin hora)' : 'Sin hora'
    }, {
      clave: 'asistio',
      titulo: 'Asistencia',
      render: r => r.asistio ? 'Asistió' : 'Ausente'
    }, {
      clave: 'metodoValidacion',
      titulo: 'Método'
    }].filter(columna => staff || !['idEstudiante', 'metodoValidacion'].includes(columna.clave))} acciones={staff ? r => gestiona(r.idEvento) && <><button className='btn btn-sm btn-outline-primary' onClick={() => abrir(r)}>Corregir</button><button className='btn btn-sm btn-outline-danger' onClick={() => {
        setError('');
        setBaja(r);
      }}>Dar de baja</button></> : undefined} />}
 <Panel open={abierto} title={edit ? 'Corregir asistencia' : 'Registrar asistencia manual'} onClose={() => {
      if (!busy) setAbierto(false);
    }}><form onSubmit={guardar}><fieldset disabled={busy} className='border-0 p-0'><Campos campos={campos} valor={form} onChange={v => setForm(v.inscripcionId !== form.inscripcionId ? {
            ...v,
            sesionId: ''
          } : v)} />{[participantes.error, sesiones.error, historica.error, error].filter(Boolean).map((e, i) => <p className='alert alert-danger mt-3' key={i}>{e}</p>)}<button className='btn btn-primary mt-3'>Guardar</button></fieldset></form></Panel>
 <Confirmacion abierto={Boolean(baja)} titulo='Dar de baja asistencia' mensaje='La baja puede afectar la validez de constancias ya emitidas.' error={error} ocupado={busy} onCerrar={() => setBaja(null)} onConfirmar={eliminar} /></main>;
}
