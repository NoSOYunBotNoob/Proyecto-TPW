import { useEffect, useRef, useState } from 'react';
import Cabecera from './comunes/CabeceraPagina';
import Tabla from './comunes/TablaDatos';
import Campos from './comunes/CamposFormulario';
import Panel from './comunes/PanelLateral';
import Confirmacion from './comunes/Confirmacion';
import { MiniaturaEspacio, PreviewFotoEspacio } from './comunes/FotoEspacio';
import useConsulta from './comunes/useConsulta';
import useArchivo from './comunes/useArchivo';
import { campo, lista, opciones } from './comunes/formatos';
import { guardarCategoria, updateCategoria, deleteCategoria } from '../services/CategoriaService';
import { guardarEspacio, updateEspacio, deleteEspacio, getFotoEspacio, guardarFotoEspacio } from '../services/EspacioService';
import { guardarTipoEspacio, updateTipoEspacio, deleteTipoEspacio } from '../services/TipoEspacioService';
import { obtenerIdentidad, obtenerMensajeError } from '../services/SesionService';
import { puede } from '../config/permisos';
import { actualizarCatalogos } from './comunes/EventosStore';
const config = {
  categorias: {
    titulo: 'Categorías',
    servicio: 'categorias',
    ruta: '/api/categoria',
    permiso: 'gestionarCategorias',
    campos: [campo('nombre', 'Nombre'), campo('descripcion', 'Descripción', 'textarea'), campo('colorIdentificador', 'Color', 'color')]
  },
  espacios: {
    titulo: 'Espacios',
    servicio: 'espacios',
    ruta: '/api/espacio',
    permiso: 'gestionarEspacios',
    campos: [campo('nombre', 'Nombre'), campo('tipoId', 'Tipo', 'select'), campo('capacidad', 'Capacidad', 'number', {
      min: 1
    }), campo('ubicacionFisica', 'Ubicación'), campo('estado', 'Estado', 'select', {
      opciones: ['DISPONIBLE', 'MANTENIMIENTO'].map(valor => ({
        valor,
        texto: valor
      }))
    }), campo('esAlAireLibre', 'Al aire libre', 'checkbox', {
      requerido: false
    })]
  },
  tipos: {
    titulo: 'Tipos de espacio',
    servicio: 'espacios',
    ruta: '/api/tipoEspacio',
    permiso: 'gestionarTiposEspacio',
    campos: [campo('nombre', 'Nombre'), campo('descripcion', 'Descripción', 'textarea')]
  }
};
export default function CatalogoComponente({
  tipo
}) {
  const operaciones = {
    categorias: [guardarCategoria, updateCategoria, deleteCategoria],
    espacios: [guardarEspacio, updateEspacio, deleteEspacio],
    tipos: [guardarTipoEspacio, updateTipoEspacio, deleteTipoEspacio]
  }[tipo];
  const cfg = config[tipo],
    autorizado = puede(obtenerIdentidad(), cfg.permiso);
  const [revision, setRevision] = useState(0),
    [busqueda, setBusqueda] = useState(''),
    [edit, setEdit] = useState(null),
    [abierto, setAbierto] = useState(false),
    [form, setForm] = useState({}),
    [error, setError] = useState(''),
    [aviso, setAviso] = useState(''),
    [ocupado, setOcupado] = useState(false),
    [baja, setBaja] = useState(null),
    [foto, setFoto] = useState(null),
    [previewUrl, setPreviewUrl] = useState(''),
    [fotoVersion, setFotoVersion] = useState(0),
    [cargandoFoto, setCargandoFoto] = useState(false);
  const archivoRef = useRef(null);
  const consulta = useConsulta(cfg.servicio, cfg.ruta, revision),
    tipos = useConsulta('espacios', tipo === 'espacios' ? '/api/tipoEspacio' : null, revision);
  const { url: imagen, error: fotoError, abrir: abrirImagen, cerrar: cerrarImagen } = useArchivo();
  const filas = lista(consulta.datos).filter(r => Object.values(r).some(v => typeof v === 'string' && v.toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es'))));
  useEffect(() => () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
  }, [previewUrl]);
  function limpiarFoto() {
    setFoto(null);
    setPreviewUrl('');
    if (archivoRef.current) archivoRef.current.value = '';
  }
  function seleccionarFoto(archivo) {
    setFoto(archivo || null);
    setPreviewUrl(archivo ? URL.createObjectURL(archivo) : '');
    setError('');
  }
  function validarFoto(archivo) {
    if (!archivo) return;
    if (!['image/jpeg', 'image/png'].includes(archivo.type) || archivo.size > 5 * 1024 * 1024) {
      throw new Error('Selecciona una imagen JPG o PNG de hasta 5 MB.');
    }
  }
  async function abrir(row) {
    setEdit(row);
    setForm(row ? Object.fromEntries(cfg.campos.map(c => [c.nombre, row[c.nombre] ?? ''])) : {
      colorIdentificador: '#244c42',
      estado: 'DISPONIBLE',
      esAlAireLibre: false
    });
    setError('');
    limpiarFoto();
    cerrarImagen();
    setAbierto(true);
    if (tipo === 'espacios' && row?.fotoLugar) {
      setCargandoFoto(true);
      try {
        await abrirImagen(async () => (await getFotoEspacio(row.id)).data);
      } finally {
        setCargandoFoto(false);
      }
    } else {
      setCargandoFoto(false);
    }
  }
  async function guardar(e) {
    e.preventDefault();
    if (ocupado) return;
    setOcupado(true);
    setError('');
    try {
      if (tipo === 'espacios') validarFoto(foto);
      const body = Object.fromEntries(cfg.campos.map(c => [c.nombre, c.tipo === 'number' || c.nombre === 'tipoId' ? Number(form[c.nombre]) : form[c.nombre]]));
      const respuesta = await (edit ? operaciones[1](edit.id, body) : operaciones[0](body));
      const guardado = respuesta?.data;
      const espacioId = edit?.id ?? guardado?.id;
      if (!edit && guardado?.id) {
        // Si falla la fotografía tras crear el espacio, pasar a modo edición evita duplicarlo al reintentar.
        setEdit(guardado);
      }
      setRevision(n => n + 1);
      actualizarCatalogos();
      if (tipo === 'espacios' && foto && espacioId) {
        await guardarFotoEspacio(espacioId, foto);
        setFotoVersion(n => n + 1);
      }
      setAbierto(false);
      limpiarFoto();
      cerrarImagen();
      setAviso(foto ? 'Espacio y fotografía guardados.' : 'Cambios guardados.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setOcupado(false);
    }
  }
  async function eliminar() {
    setOcupado(true);
    setError('');
    try {
      await operaciones[2](baja.id);
      setBaja(null);
      setRevision(n => n + 1);
      actualizarCatalogos();
      setAviso('Se dio de baja el registro.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setOcupado(false);
    }
  }
  function cargarFoto(row) {
    return abrir(row);
  }
  async function guardarFoto() {
    if (!foto || !edit || ocupado) return;
    setOcupado(true);
    setError('');
    try {
      validarFoto(foto);
      await guardarFotoEspacio(edit.id, foto);
      await abrirImagen(async () => (await getFotoEspacio(edit.id)).data);
      limpiarFoto();
      setAviso('Fotografía guardada.');
      setFotoVersion(n => n + 1);
      setRevision(n => n + 1);
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setOcupado(false);
    }
  }
  const campos = cfg.campos.map(c => c.nombre === 'tipoId' ? {
    ...c,
    opciones: opciones(lista(tipos.datos))
  } : c);
  const columnas = [
    ...(tipo === 'espacios' ? [{
      clave: 'fotoLugar',
      titulo: 'Fotografía',
      render: r => <MiniaturaEspacio espacio={r} version={fotoVersion} onClick={() => cargarFoto(r)} />
    }] : []),
    ...campos.filter(c => c.tipo !== 'checkbox').map(c => ({
      clave: c.nombre,
      titulo: c.etiqueta,
      render: r => c.nombre === 'tipoId' ? lista(tipos.datos).find(t => String(t.id) === String(r.tipoId))?.nombre || r.tipo?.nombre || 'Sin tipo disponible' : String(r[c.nombre] ?? '—')
    }))
  ];
  return <main className='ei-main'><Cabecera seccion='Catálogos' titulo={cfg.titulo}>{autorizado && <button className='btn btn-primary' onClick={() => abrir(null)}>Crear registro</button>}</Cabecera>
    {aviso && <p className='alert alert-info' role='status'>{aviso}</p>}{fotoError && <p className='alert alert-danger' role='alert'>{fotoError}</p>}{consulta.error && <p className='alert alert-danger' role='alert'>{consulta.error}<button className='btn btn-link' onClick={() => setRevision(n => n + 1)}>Reintentar</button></p>}
    <label className='form-label' htmlFor={'buscar-' + tipo}>Buscar por nombre o descripción</label><input id={'buscar-' + tipo} className='form-control mb-3' type='search' value={busqueda} onChange={e => setBusqueda(e.target.value)} />
    {consulta.cargando ? <p role='status'>Cargando…</p> : <Tabla filas={filas} columnas={columnas} acciones={row => <>{autorizado && <><button className='btn btn-sm btn-outline-primary' onClick={() => abrir(row)}>Editar</button><button className='btn btn-sm btn-outline-danger' onClick={() => {
          setError('');
          setBaja(row);
        }}>Dar de baja</button></>}{tipo === 'espacios' && <button className='btn btn-sm btn-outline-secondary' onClick={() => cargarFoto(row)}>Fotografía</button>}</>} />}
    <Panel open={abierto} title={(edit ? 'Detalle y edición' : 'Nuevo registro') + ' · ' + cfg.titulo} onClose={() => {
      if (!ocupado) { setAbierto(false); limpiarFoto(); cerrarImagen(); }
    }}>
      {tipos.error && <p className='alert alert-danger'>{tipos.error}</p>}
      {tipo === 'espacios' && <PreviewFotoEspacio nombre={form.nombre || edit?.nombre} urlLocal={previewUrl} urlRemota={imagen} cargando={cargandoFoto} />}
      <form onSubmit={guardar}><fieldset disabled={ocupado || !autorizado} className='border-0 p-0'><Campos campos={campos} valor={form} onChange={setForm} />{tipo === 'espacios' && autorizado && <div className='mt-3'><label className='form-label' htmlFor='foto-espacio'>{edit ? 'Actualizar fotografía · JPG o PNG, hasta 5 MB' : 'Fotografía opcional · JPG o PNG, hasta 5 MB'}</label><input ref={archivoRef} id='foto-espacio' type='file' accept='image/jpeg,image/png' className='form-control' onChange={e => seleccionarFoto(e.target.files[0] || null)} /></div>}{error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}{autorizado && <div className='ei-actions mt-3'><button className='btn btn-primary' disabled={tipos.cargando || ocupado}>{ocupado ? 'Guardando…' : 'Guardar'}</button>{tipo === 'espacios' && edit && <button type='button' className='btn btn-outline-primary' disabled={!foto || ocupado} onClick={guardarFoto}>Guardar fotografía</button>}</div>}</fieldset></form>
    </Panel><Confirmacion abierto={Boolean(baja)} titulo='Dar de baja' mensaje='El registro dejará de estar disponible. ¿Quieres continuar?' error={error} ocupado={ocupado} onCerrar={() => setBaja(null)} onConfirmar={eliminar} />
  </main>;
}
