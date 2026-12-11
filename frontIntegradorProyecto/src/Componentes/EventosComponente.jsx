import { useState } from 'react';
import { Link } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Tabla from './comunes/TablaDatos';
import Campos from './comunes/CamposFormulario';
import Panel from './comunes/PanelLateral';
import Confirmacion from './comunes/Confirmacion';
import useConsulta from './comunes/useConsulta';
import { campo, lista, opciones } from './comunes/formatos';
import { useEventos, actualizarCatalogos } from './comunes/EventosStore';
import { obtenerIdentidad, tieneRol, obtenerMensajeError } from '../services/SesionService';
import { puedeParticipar } from '../config/permisos';
import { guardarEvento, updateEvento, deleteEvento } from '../services/EventoService';
import { agendaFinalizada } from './operacion/validacionAgenda';
export default function EventosComponente() {
  const {
      eventos,
      gestiona,
      cargando,
      error: fallo
    } = useEventos(),
    identidad = obtenerIdentidad(),
    admin = tieneRol('ROLE_ADMINISTRADOR'),
    gestor = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR');
  const [busqueda, setBusqueda] = useState(''),
    [pagina, setPagina] = useState(0),
    [soloMios, setSoloMios] = useState(false),
    [form, setForm] = useState({}),
    [edit, setEdit] = useState(null),
    [abierto, setAbierto] = useState(false),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [busy, setBusy] = useState(false),
    [baja, setBaja] = useState(null);
  const categorias = useConsulta('categorias', '/api/categoria'),
    espacios = useConsulta('espacios', '/api/espacio'),
    organizadores = useConsulta('usuarios', admin ? '/api/usuarios/organizadores' : null),
    agendasPublicas = useConsulta('agenda', !gestor ? '/api/agenda?publicada=true' : null);
  const tieneAgendaVigente = eventoId => {
    const delEvento = lista(agendasPublicas.datos).filter(a => !a.eliminado && String(a.eventoId) === String(eventoId));
    return delEvento.some(a => a.estadoDisponibilidad === 'RESERVADO' && !agendaFinalizada(a));
  };
  function abrir(row) {
    setEdit(row);
    setForm(row ? {
      ...row
    } : {
      organizadorId: identidad.usuarioId
    });
    setError('');
    setAbierto(true);
  }
  const elegido = lista(espacios.datos).find(e => String(e.id) === String(form.espacioId));
  async function guardar(e) {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      if (edit && !gestiona(edit.id)) throw Error('El evento no está a tu cargo.');
      if (!elegido || elegido.estado !== 'DISPONIBLE') throw Error('Selecciona un espacio disponible.');
      if (Number(form.cupoMaximo) > elegido.capacidad) throw Error('El cupo supera la capacidad del espacio.');
      if (edit && String(form.espacioId) !== String(edit.espacioId)) throw Error('Utiliza el traslado de sede del detalle para cambiar de espacio.');
      const body = {
        titulo: form.titulo.trim(),
        descripcion: form.descripcion.trim(),
        categoriaId: Number(form.categoriaId),
        espacioId: Number(form.espacioId),
        organizadorId: admin ? Number(form.organizadorId) : Number(identidad.usuarioId),
        cupoMaximo: Number(form.cupoMaximo),
        esAlAireLibre: elegido.esAlAireLibre,
        ...(edit ? {
          estado: edit.estado
        } : {})
      };
      await (edit ? updateEvento(edit.id, body) : guardarEvento(body));
      setAbierto(false);
      actualizarCatalogos();
      setAviso('Evento guardado. Continúa con su programación en Agenda.');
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
      await deleteEvento(baja.id);
      setBaja(null);
      actualizarCatalogos();
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  const campos = [campo('titulo', 'Título', 'text', {
    maxLength: 200
  }), campo('descripcion', 'Descripción', 'textarea', {
    maxLength: 1000
  }), campo('categoriaId', 'Categoría', 'select', {
    opciones: opciones(lista(categorias.datos))
  }), campo('espacioId', 'Espacio', 'select', {
    opciones: opciones(lista(espacios.datos).filter(e => e.estado === 'DISPONIBLE' || e.id === edit?.espacioId)),
    deshabilitado: Boolean(edit)
  }), campo('cupoMaximo', 'Cupo máximo', 'number', {
    min: 1,
    max: elegido?.capacidad
  }), ...(admin ? [campo('organizadorId', 'Organizador aprobado', 'select', {
    opciones: lista(organizadores.datos).map(o => ({
      valor: o.usuarioId,
      texto: [o.nombre, o.apellidos].join(' ')
    }))
  })] : [])];
  const filas = eventos.filter(e => (!soloMios || String(e.organizadorId) === String(identidad.usuarioId)) && [e.titulo, e.descripcion].join(' ').toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')));
  const paginas = Math.max(1, Math.ceil(filas.length / 9)), actual = Math.min(pagina, paginas - 1);
  return <main className='ei-main'><Cabecera titulo='Eventos' descripcion='Consulta la programación y participa en los eventos.'>{gestor && <button className='btn btn-primary' onClick={() => abrir(null)}>Nuevo evento</button>}</Cabecera>{aviso && <p className='alert alert-success' role='status'>{aviso}</p>}{fallo && <p className='alert alert-danger'>{fallo}<button className='btn btn-link' onClick={actualizarCatalogos}>Reintentar</button></p>}
 <div className='card mb-3'><div className='card-body'><label className='form-label' htmlFor='buscar-evento'>Buscar eventos</label><input id='buscar-evento' type='search' className='form-control' value={busqueda} onChange={e => setBusqueda(e.target.value)} />{gestor && <label className='form-check mt-3'><input className='form-check-input' type='checkbox' checked={soloMios} onChange={e => setSoloMios(e.target.checked)} />Solo los eventos a mi cargo</label>}</div></div>
 {cargando ? <p role='status'>Cargando eventos…</p> : !gestor ? <>
   <div className='ei-activity-grid'>{filas.slice(actual * 9, (actual + 1) * 9).map(evento => <article className='card ei-activity-card' key={evento.id}><div className='card-body'><span className='ei-eyebrow'>{lista(categorias.datos).find(c => String(c.id) === String(evento.categoriaId))?.nombre || 'Comunidad ITCH'}</span><h2 className='h4'>{evento.titulo}</h2><p>{evento.descripcion}</p><p className='text-body-secondary'><i className='bi bi-geo-alt me-1' aria-hidden='true' />{lista(espacios.datos).find(s => String(s.id) === String(evento.espacioId))?.nombre || 'Consulta la sede en el detalle'}</p><div className='ei-actions'><Link className='btn btn-primary' to={'/eventos/' + evento.id}>Conocer actividad</Link>{puedeParticipar(identidad) && !['CANCELADO', 'FINALIZADO'].includes(evento.estado) && tieneAgendaVigente(evento.id) && <Link className='btn btn-outline-primary' to={'/inscripciones?eventoId=' + evento.id}>Quiero participar</Link>}</div></div></article>)}</div>
   {!filas.length && <p>No encontramos actividades con esa búsqueda.</p>}
   {paginas > 1 && <nav className='ei-pagination mt-4' aria-label='Páginas de eventos'><span>{actual + 1} / {paginas}</span><div className='ei-actions'><button className='btn btn-outline-secondary' disabled={!actual} onClick={() => setPagina(actual - 1)}>Anterior</button><button className='btn btn-outline-secondary' disabled={actual === paginas - 1} onClick={() => setPagina(actual + 1)}>Siguiente</button></div></nav>}
 </> : <Tabla filas={filas} columnas={[{
      clave: 'titulo',
      titulo: 'Evento'
    }, {
      clave: 'espacioId',
      titulo: 'Espacio',
      render: e => lista(espacios.datos).find(s => s.id === e.espacioId)?.nombre || 'Espacio no disponible'
    }, {
      clave: 'cupoMaximo',
      titulo: 'Cupo'
    }, {
      clave: 'estado',
      titulo: 'Estado'
    }]} acciones={row => <><Link className='btn btn-sm btn-primary' to={'/eventos/' + row.id}>Ver evento</Link>{gestiona(row.id) && <><button className='btn btn-sm btn-outline-primary' onClick={() => abrir(row)}>Editar</button><button className='btn btn-sm btn-outline-danger' onClick={() => {
          setError('');
          setBaja(row);
        }}>Dar de baja</button></>}</>} />}
 <Panel open={abierto} title={edit ? 'Editar evento' : 'Nuevo evento'} onClose={() => {
      if (!busy) setAbierto(false);
    }}><form onSubmit={guardar}><fieldset className='border-0 p-0' disabled={busy}><Campos campos={campos} valor={form} onChange={setForm} />{[categorias.error, espacios.error, organizadores.error, error].filter(Boolean).map((e, i) => <p key={i} className='alert alert-danger mt-3' role='alert'>{e}</p>)}<button className='btn btn-primary mt-3' disabled={categorias.cargando || espacios.cargando || organizadores.cargando}>Guardar evento</button></fieldset></form></Panel>
 <Confirmacion abierto={Boolean(baja)} titulo='Dar de baja evento' mensaje='Si tiene agendas vigentes, primero debes cancelarlas desde su programación.' error={error} ocupado={busy} onCerrar={() => setBaja(null)} onConfirmar={eliminar} /></main>;
}
