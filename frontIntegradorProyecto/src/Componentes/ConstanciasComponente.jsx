import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Tabla from './comunes/TablaDatos';
import Campos from './comunes/CamposFormulario';
import Panel from './comunes/PanelLateral';
import Confirmacion from './comunes/Confirmacion';
import useConsulta from './comunes/useConsulta';
import useArchivo from './comunes/useArchivo';
import useParticipantes from './comunes/useParticipantes';
import { campo, lista, opciones, fecha } from './comunes/formatos';
import { useEventos } from './comunes/EventosStore';
import { obtenerIdentidad, tieneRol, obtenerMensajeError } from '../services/SesionService';
import { emitirConstancia, editarPlantillaConstancia, eliminarConstancia, obtenerPdfConstancia } from '../services/ConstanciaService';
import { resumenAsistencia } from '../services/AsistenciaService';
import Result from './operacion/Results';
export default function ConstanciasComponente() {
  const [params] = useSearchParams(),
    identidad = obtenerIdentidad(),
    staff = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR'),
    {
      eventos,
      gestiona
    } = useEventos();
  const [form, setForm] = useState({
      eventoId: params.get('eventoId') || '',
      plantillaUsada: 'PLANTILLA_BASICA'
    }),
    [revision, setRevision] = useState(0),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [resumen, setResumen] = useState(null),
    [baja, setBaja] = useState(null),
    [edit, setEdit] = useState(null),
    [plantilla, setPlantilla] = useState('');
  const consulta = useConsulta('constancias', staff ? '/api/constancia' : '/api/constancia/estudiante/' + identidad.usuarioId, revision),
    participantes = useParticipantes(form.eventoId);
  const { url: pdf, error: pdfError, abrir: abrirPdf, cerrar: cerrarPdf } = useArchivo();
  async function revisar(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const data = await resumenAsistencia(form.eventoId, form.estudianteId);
      setResumen({
        totalSesiones: data.totalSesiones,
        sesionesAsistidas: data.sesionesAsistidas,
        porcentaje: data.porcentaje,
        cumple: data.cumple,
        registrosPorRevisar: data.registrosPorRevisar
      });
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  async function emitir() {
    setBusy(true);
    setError('');
    try {
      if (!gestiona(form.eventoId)) throw Error('El evento no está a tu cargo.');
      await emitirConstancia({
        idEvento: Number(form.eventoId),
        idEstudiante: Number(form.estudianteId),
        plantillaUsada: form.plantillaUsada
      });
      setRevision(n => n + 1);
      setAviso('Constancia disponible.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  async function verPdf(row) { await abrirPdf(() => obtenerPdfConstancia(row.id)); }
  async function eliminar() {
    setBusy(true);
    try {
      await eliminarConstancia(baja.id);
      setBaja(null);
      setRevision(n => n + 1);
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  async function guardarPlantilla(e) {
    e.preventDefault();
    setBusy(true);
    try {
      await editarPlantillaConstancia(edit.id, plantilla);
      setEdit(null);
      setRevision(n => n + 1);
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  const alumnos = [...new Set(participantes.filas.map(r => r.estudianteId))].map(id => ({
    valor: id,
    texto: participantes.nombre(id)
  }));
  return <main className='ei-main'><Cabecera titulo={staff ? 'Constancias de participantes' : 'Mis constancias'} descripcion='Consulta y descarga los documentos que cumplen las sesiones requeridas.' />{aviso && <p className='alert alert-success'>{aviso}</p>}{[error, consulta.error, pdfError].filter(Boolean).map((e, i) => <p className='alert alert-danger' role='alert' key={i}>{e}</p>)}
 {staff && <section className='card mb-4'><div className='card-body'><h2 className='h4'>Emitir constancia</h2><p>La emisión es por evento y estudiante. Requiere todas las sesiones aplicables terminadas y asistidas, excluyendo canceladas.</p><form onSubmit={revisar}><Campos campos={[campo('eventoId', 'Evento a cargo', 'select', {
            opciones: opciones(eventos.filter(e => gestiona(e.id)))
          }), campo('estudianteId', 'Participante', 'select', {
            opciones: alumnos
          }), campo('plantillaUsada', 'Plantilla')]} valor={form} onChange={v => {
            setForm(v.eventoId !== form.eventoId ? {
              ...v,
              estudianteId: ''
            } : v);
            setResumen(null);
          }} />{participantes.error && <p className='alert alert-danger'>{participantes.error}</p>}<button className='btn btn-outline-primary mt-3' disabled={busy}>Comprobar asistencia</button></form>{resumen && <><Result data={resumen} /><button className='btn btn-primary mt-3' disabled={busy || !resumen.cumple} onClick={emitir}>Emitir constancia</button></>}</div></section>}
 {consulta.cargando ? <p role='status'>Cargando constancias…</p> : <Tabla filas={lista(consulta.datos).filter(r => !form.eventoId || String(r.idEvento) === String(form.eventoId))} columnas={[{
      clave: 'folioUnico',
      titulo: 'Folio'
    }, {
      clave: 'tituloEvento',
      titulo: 'Evento'
    }, {
      clave: 'nombreEstudiante',
      titulo: 'Participante'
    }, {
      clave: 'fechaEmision',
      titulo: 'Emisión',
      render: r => fecha(r.fechaEmision)
    }].filter(columna => staff || columna.clave !== 'nombreEstudiante')} acciones={r => <><button className='btn btn-sm btn-primary' onClick={() => verPdf(r)}>Ver constancia</button>{staff && gestiona(r.idEvento) && <><button className='btn btn-sm btn-outline-primary' onClick={() => {
          setEdit(r);
          setPlantilla(r.plantillaUsada);
        }}>Plantilla</button><button className='btn btn-sm btn-outline-danger' onClick={() => {
          setError('');
          setBaja(r);
        }}>Dar de baja</button></>}</>} />}
 <Panel open={Boolean(pdf)} title='Constancia PDF' onClose={() => cerrarPdf()} wide footer={pdf && <a className='btn btn-primary' href={pdf} download='constancia.pdf'>Descargar PDF</a>}>{pdf && <iframe src={pdf} title='Vista previa de constancia' className='ei-documento' />}</Panel>
 <Panel open={Boolean(edit)} title='Editar plantilla' onClose={() => setEdit(null)}><form onSubmit={guardarPlantilla}><label className='form-label' htmlFor='plantilla'>Plantilla</label><input id='plantilla' className='form-control' required value={plantilla} onChange={e => setPlantilla(e.target.value)} /><button className='btn btn-primary mt-3' disabled={busy}>Guardar</button></form></Panel>
 <Confirmacion abierto={Boolean(baja)} titulo='Dar de baja constancia' mensaje='El documento dejará de estar disponible.' error={error} ocupado={busy} onCerrar={() => setBaja(null)} onConfirmar={eliminar} /></main>;
}
