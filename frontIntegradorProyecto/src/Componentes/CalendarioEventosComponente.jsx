import { useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import Cabecera from './comunes/CabeceraPagina';
import Panel from './comunes/PanelLateral';
import Campos from './comunes/CamposFormulario';
import Confirmacion from './comunes/Confirmacion';
import useConsulta from './comunes/useConsulta';
import { campo, fecha, lista, opciones } from './comunes/formatos';
import { useEventos, actualizarCatalogos } from './comunes/EventosStore';
import { obtenerIdentidad, obtenerMensajeError, tieneRol } from '../services/SesionService';
import { puedeParticipar } from '../config/permisos';
import { guardarEvento } from '../services/EventoService';
import { evaluarClimaSesion } from '../services/ClimaService';
import { datos } from '../services/DominioService';
import { AgendaFields } from './operacion/Forms';
import { schemas, states } from './operacion/schemas';
import {
  construirAgendaInicial,
  momentoLocal,
  normalizarFechaHoraApi,
  normalizarHoraApi,
  sesionFinalizada,
  validarAgenda,
} from './operacion/validacionAgenda';
import EventosComponente from './EventosComponente';
import ClimaComponente from './ClimaComponente';
import OperacionComponente from './OperacionComponente';

const DIAS_SEMANA = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];
const MESES = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
];

const ESTADO_SESION = {
  RESERVADO: { texto: 'Programada', clase: 'ei-status' },
  POSPUESTO: { texto: 'Pospuesta', clase: 'ei-status-warning' },
  CANCELADO: { texto: 'Cancelada', clase: 'ei-status-danger' },
  BLOQUEADO: { texto: 'Bloqueada', clase: 'ei-status-neutral' },
};

const ESTADO_EVAL_CLIMA = {
  ALERTA: { texto: 'Alerta de clima', clase: 'ei-cal-climate-alert' },
  SIN_RIESGO: { texto: 'Clima favorable', clase: 'ei-cal-climate-ok' },
  OMITIDA: { texto: 'Recinto interior', clase: 'ei-cal-climate-muted' },
  PENDIENTE: { texto: 'Evaluación pendiente', clase: 'ei-cal-climate-muted' },
  ERROR: { texto: 'Sin pronóstico', clase: 'ei-cal-climate-muted' },
};

function formatearIso(anio, mes, dia) {
  return `${anio}-${String(mes + 1).padStart(2, '0')}-${String(dia).padStart(2, '0')}`;
}

function construirCuadricula(anio, mes) {
  const primero = new Date(anio, mes, 1);
  const offsetInicio = (primero.getDay() + 6) % 7; // Lunes = 0
  const inicio = new Date(anio, mes, 1 - offsetInicio);
  const celdas = [];
  for (let i = 0; i < 42; i += 1) {
    const actual = new Date(inicio.getFullYear(), inicio.getMonth(), inicio.getDate() + i);
    celdas.push({
      iso: formatearIso(actual.getFullYear(), actual.getMonth(), actual.getDate()),
      dia: actual.getDate(),
      mesActual: actual.getMonth() === mes,
    });
  }
  return celdas;
}

function fechaLarga(iso) {
  if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return iso || '';
  const [y, m, d] = iso.split('-').map(Number);
  return new Intl.DateTimeFormat('es-MX', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(new Date(y, m - 1, d));
}

function horaCorta(valor) {
  return valor ? String(valor).slice(0, 5) : '';
}

export default function CalendarioEventosComponente({ vistaInicial = 'calendario' }) {
  const [params] = useSearchParams();
  const identidad = obtenerIdentidad();
  const { eventos, gestiona, cargando: cargandoEventos, error: errorEventos } = useEventos();
  const admin = tieneRol('ROLE_ADMINISTRADOR');
  const staff = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR');
  const participa = puedeParticipar(identidad);

  const hoyIso = useMemo(() => momentoLocal().fecha, []);
  const [vista, setVista] = useState(vistaInicial === 'clima' && staff ? 'clima' : vistaInicial);
  const [anioMes, setAnioMes] = useState(() => {
    const [y, m] = hoyIso.split('-').map(Number);
    return { anio: y, mes: m - 1 };
  });
  const [diaSeleccionado, setDiaSeleccionado] = useState(hoyIso);
  const [filtroRapido, setFiltroRapido] = useState('todos');
  const [busqueda, setBusqueda] = useState('');
  const [eventoFiltro, setEventoFiltro] = useState(params.get('eventoId') || '');
  const [revision, setRevision] = useState(0);
  const [aviso, setAviso] = useState('');
  const [error, setError] = useState('');
  const [evaluandoId, setEvaluandoId] = useState(null);

  // Paneles rápidos de gestión desde el calendario
  const [panelEvento, setPanelEvento] = useState(false);
  const [formEvento, setFormEvento] = useState({});
  const [panelAgenda, setPanelAgenda] = useState(false);
  const [formAgenda, setFormAgenda] = useState({});
  const [sesionEditar, setSesionEditar] = useState(null);
  const [formSesion, setFormSesion] = useState({});
  const [sesionCancelar, setSesionCancelar] = useState(null);
  const [busy, setBusy] = useState(false);

  const agendasConsulta = useConsulta('agenda', staff ? '/api/agenda' : '/api/agenda?publicada=true', revision);
  const espaciosConsulta = useConsulta('espacios', '/api/espacio');
  const categoriasConsulta = useConsulta('categorias', '/api/categoria');
  const organizadoresConsulta = useConsulta('usuarios', admin && panelEvento ? '/api/usuarios/organizadores' : null);
  const climaHistorialConsulta = useConsulta('clima', staff ? '/api/clima/historial' : null, revision);
  const evaluacionesClimaConsulta = useConsulta('agenda', staff ? '/api/agenda/evaluaciones-clima' : null, revision);

  const espaciosPorId = useMemo(
    () => new Map(lista(espaciosConsulta.datos).map((e) => [String(e.id), e])),
    [espaciosConsulta.datos],
  );
  const categoriasPorId = useMemo(
    () => new Map(lista(categoriasConsulta.datos).map((c) => [String(c.id), c])),
    [categoriasConsulta.datos],
  );
  const eventosPorId = useMemo(
    () => new Map(eventos.map((e) => [String(e.id), e])),
    [eventos],
  );

  const climaPorEvento = useMemo(() => {
    const mapa = new Map();
    const registros = [...lista(climaHistorialConsulta.datos)].sort((a, b) =>
      String(b.fechaConsulta || '').localeCompare(String(a.fechaConsulta || '')),
    );
    for (const item of registros) {
      const clave = String(item.eventoId);
      if (!mapa.has(clave)) mapa.set(clave, item);
    }
    return mapa;
  }, [climaHistorialConsulta.datos]);

  const evaluacionPorSesion = useMemo(() => {
    const mapa = new Map();
    for (const item of lista(evaluacionesClimaConsulta.datos)) {
      const clave = String(item.sesionId);
      if (!mapa.has(clave)) mapa.set(clave, item);
    }
    return mapa;
  }, [evaluacionesClimaConsulta.datos]);

  const sesiones = useMemo(() => {
    const todas = [];
    for (const agenda of lista(agendasConsulta.datos)) {
      if (agenda.eliminado) continue;
      for (const sesion of lista(agenda.sesiones)) {
        if (sesion.eliminado || !sesion.fecha) continue;
        const evento = eventosPorId.get(String(sesion.eventoId ?? agenda.eventoId));
        const espacio = espaciosPorId.get(String(sesion.espacioId ?? agenda.espacioId ?? evento?.espacioId));
        const categoria = evento ? categoriasPorId.get(String(evento.categoriaId)) : null;
        const climaEvento = climaPorEvento.get(String(sesion.eventoId ?? agenda.eventoId)) || null;
        const evalClima = evaluacionPorSesion.get(String(sesion.id)) || null;
        const alAireLibre = Boolean(espacio?.esAlAireLibre ?? evento?.esAlAireLibre);
        const tieneAlertaClima = evalClima?.estado === 'ALERTA' || Boolean(climaEvento?.alertaRiesgo);
        todas.push({
          ...sesion,
          agendaId: sesion.agendaId ?? agenda.id,
          eventoId: sesion.eventoId ?? agenda.eventoId,
          espacioId: sesion.espacioId ?? agenda.espacioId,
          publicada: Boolean(agenda.publicada),
          evento,
          espacio,
          categoria,
          climaEvento,
          evalClima,
          alAireLibre,
          tieneAlertaClima,
        });
      }
    }
    return todas.sort((a, b) => (a.fecha + a.horaInicio).localeCompare(b.fecha + b.horaInicio));
  }, [agendasConsulta.datos, eventosPorId, espaciosPorId, categoriasPorId, climaPorEvento, evaluacionPorSesion]);

  const sesionesFiltradas = useMemo(() => {
    const texto = busqueda.trim().toLocaleLowerCase('es');
    return sesiones.filter((item) => {
      if (eventoFiltro && String(item.eventoId) !== String(eventoFiltro)) return false;
      if (filtroRapido === 'aire_libre' && !item.alAireLibre) return false;
      if (filtroRapido === 'alerta_clima' && !item.tieneAlertaClima) return false;
      if (filtroRapido === 'mios' && !gestiona(item.eventoId)) return false;
      if (!texto) return true;
      const buscable = [
        item.evento?.titulo,
        item.evento?.descripcion,
        item.espacio?.nombre,
        item.categoria?.nombre,
      ]
        .filter(Boolean)
        .join(' ')
        .toLocaleLowerCase('es');
      return buscable.includes(texto);
    });
  }, [sesiones, eventoFiltro, filtroRapido, busqueda, gestiona]);

  const sesionesPorDia = useMemo(() => {
    const mapa = new Map();
    for (const item of sesionesFiltradas) {
      if (!mapa.has(item.fecha)) mapa.set(item.fecha, []);
      mapa.get(item.fecha).push(item);
    }
    return mapa;
  }, [sesionesFiltradas]);

  const prefijoMes = `${anioMes.anio}-${String(anioMes.mes + 1).padStart(2, '0')}`;
  const kpisMes = useMemo(() => {
    const delMes = sesiones.filter((s) => s.fecha.startsWith(prefijoMes));
    const eventosUnicos = new Set(delMes.map((s) => String(s.eventoId)));
    const aireLibre = delMes.filter((s) => s.alAireLibre && s.estadoDisponibilidad !== 'CANCELADO').length;
    const alertas = delMes.filter((s) => s.tieneAlertaClima && s.estadoDisponibilidad !== 'CANCELADO').length;
    return {
      sesionesMes: delMes.length,
      eventosMes: eventosUnicos.size,
      aireLibre,
      alertas,
    };
  }, [sesiones, prefijoMes]);

  const celdas = useMemo(() => construirCuadricula(anioMes.anio, anioMes.mes), [anioMes.anio, anioMes.mes]);
  const sesionesDelDia = sesionesPorDia.get(diaSeleccionado) || [];

  function cambiarMes(delta) {
    setAnioMes(({ anio, mes }) => {
      const siguiente = new Date(anio, mes + delta, 1);
      return { anio: siguiente.getFullYear(), mes: siguiente.getMonth() };
    });
  }

  function irAHoy() {
    const [y, m] = hoyIso.split('-').map(Number);
    setAnioMes({ anio: y, mes: m - 1 });
    setDiaSeleccionado(hoyIso);
  }

  async function evaluarSesion(sesion) {
    if (evaluandoId) return;
    setEvaluandoId(sesion.id);
    setError('');
    setAviso('');
    try {
      const resultado = await evaluarClimaSesion(sesion.id);
      setRevision((n) => n + 1);
      const estado = resultado?.estado || 'completada';
      setAviso(
        estado === 'ALERTA'
          ? `Alerta climática registrada para ${sesion.evento?.titulo || 'la sesión'}. No se modificó la programación automáticamente; decide manualmente si mantener, reprogramar, trasladar o cancelar.`
          : `Evaluación climática completada (${ESTADO_EVAL_CLIMA[estado]?.texto || estado}). La programación permanece sin cambios.`,
      );
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setEvaluandoId(null);
    }
  }

  function abrirNuevoEvento() {
    setFormEvento({ organizadorId: identidad.usuarioId });
    setError('');
    setPanelEvento(true);
  }

  async function guardarNuevoEvento(event) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      const elegido = lista(espaciosConsulta.datos).find((e) => String(e.id) === String(formEvento.espacioId));
      if (!elegido || elegido.estado !== 'DISPONIBLE') throw Error('Selecciona un espacio disponible.');
      if (Number(formEvento.cupoMaximo) > elegido.capacidad) throw Error('El cupo supera la capacidad del espacio.');
      await guardarEvento({
        titulo: formEvento.titulo.trim(),
        descripcion: formEvento.descripcion.trim(),
        categoriaId: Number(formEvento.categoriaId),
        espacioId: Number(formEvento.espacioId),
        organizadorId: admin ? Number(formEvento.organizadorId) : Number(identidad.usuarioId),
        cupoMaximo: Number(formEvento.cupoMaximo),
        esAlAireLibre: elegido.esAlAireLibre,
      });
      setPanelEvento(false);
      actualizarCatalogos();
      setRevision((n) => n + 1);
      setAviso('Evento creado. Ahora puedes programarle un horario desde «Programar horario».');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }

  function abrirNuevaAgenda(fechaBase = diaSeleccionado) {
    setFormAgenda(
      construirAgendaInicial(
        fechaBase,
        eventoFiltro ? { eventoId: eventoFiltro } : {},
      ),
    );
    setError('');
    setPanelAgenda(true);
  }

  async function guardarNuevaAgenda(event) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      const body = {
        eventoId: Number(formAgenda.eventoId),
        fechaInicio: formAgenda.fechaInicio,
        fechaFin: formAgenda.fechaFin,
        horaInicio: normalizarHoraApi(formAgenda.horaInicio),
        horaFin: normalizarHoraApi(formAgenda.horaFin),
        estadoDisponibilidad: 'RESERVADO',
        publicada: true,
        inscripcionInicio: normalizarFechaHoraApi(formAgenda.inscripcionInicio),
        inscripcionFin: normalizarFechaHoraApi(formAgenda.inscripcionFin),
      };
      if (!body.eventoId || Number.isNaN(body.eventoId)) throw Error('Selecciona un evento.');
      const errores = validarAgenda(body, null, true);
      if (Object.keys(errores).length) throw Error(Object.values(errores).join(' '));
      if (!gestiona(body.eventoId)) throw Error('El evento no está a tu cargo.');
      await datos('agenda', '/api/agenda', { method: 'POST', body });
      setPanelAgenda(false);
      setRevision((n) => n + 1);
      if (body.fechaInicio) {
        const [y, m] = body.fechaInicio.split('-').map(Number);
        setAnioMes({ anio: y, mes: m - 1 });
        setDiaSeleccionado(body.fechaInicio);
      }
      setAviso('Horario programado, publicado y agregado al calendario.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }

  function abrirEditarSesion(sesion) {
    setSesionEditar(sesion);
    setFormSesion({
      fecha: sesion.fecha,
      horaInicio: horaCorta(sesion.horaInicio),
      horaFin: horaCorta(sesion.horaFin),
      estadoDisponibilidad: sesion.estadoDisponibilidad,
      motivo: '',
    });
    setError('');
  }

  async function guardarCambioSesion(event) {
    event.preventDefault();
    if (busy || !sesionEditar) return;
    setBusy(true);
    setError('');
    try {
      const errores = validarAgenda(formSesion, sesionEditar, true);
      if (Object.keys(errores).length) throw Error(Object.values(errores).join(' '));
      await datos('agenda', `/api/agenda/${sesionEditar.agendaId}/sesiones/${sesionEditar.fechaOriginal}`, {
        method: 'PUT',
        body: {
          ...formSesion,
          revisionEsperada: sesionEditar.revision ?? null,
        },
      });
      setSesionEditar(null);
      setRevision((n) => n + 1);
      if (formSesion.fecha) setDiaSeleccionado(formSesion.fecha);
      setAviso('Sesión reprogramada correctamente.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }

  async function confirmarCancelacionSesion() {
    if (busy || !sesionCancelar) return;
    setBusy(true);
    setError('');
    try {
      await datos('agenda', `/api/agenda/${sesionCancelar.agendaId}/sesiones/${sesionCancelar.fechaOriginal}`, {
        method: 'DELETE',
      });
      setSesionCancelar(null);
      setRevision((n) => n + 1);
      setAviso('Sesión cancelada.');
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }

  const espacioEventoElegido = lista(espaciosConsulta.datos).find(
    (e) => String(e.id) === String(formEvento.espacioId),
  );
  const camposEvento = [
    campo('titulo', 'Título', 'text', { maxLength: 200 }),
    campo('descripcion', 'Descripción', 'textarea', { maxLength: 1000 }),
    campo('categoriaId', 'Categoría', 'select', { opciones: opciones(lista(categoriasConsulta.datos)) }),
    campo('espacioId', 'Espacio', 'select', {
      opciones: opciones(lista(espaciosConsulta.datos).filter((e) => e.estado === 'DISPONIBLE')),
    }),
    campo('cupoMaximo', 'Cupo máximo', 'number', { min: 1, max: espacioEventoElegido?.capacidad }),
    ...(admin
      ? [
          campo('organizadorId', 'Organizador aprobado', 'select', {
            opciones: lista(organizadoresConsulta.datos).map((o) => ({
              valor: o.usuarioId,
              texto: [o.nombre, o.apellidos].join(' '),
            })),
          }),
        ]
      : []),
  ];

  const camposAgenda = schemas.agenda.fields.map((f) =>
    f.name === 'eventoId' ? { ...f, managedOnly: true } : f,
  );

  const pestanas = [
    ['calendario', 'Calendario', 'calendar3'],
    ['eventos', 'Lista de eventos', 'list-ul'],
    ...(staff ? [['clima', 'Clima y alertas', 'cloud-sun'], ['agenda_avanzada', 'Agendas y herramientas', 'sliders']] : []),
  ];

  const cargando = cargandoEventos || agendasConsulta.cargando;

  return (
    <main className='ei-main vista-principal'>
      <Cabecera
        seccion='Programación · Eventos · Clima'
        titulo='Calendario de eventos'
        descripcion='Visualiza las sesiones programadas por día, consulta el estado del clima y gestiona eventos y horarios desde una misma vista.'
      >
        {staff && (
          <div className='ei-actions'>
            <button type='button' className='btn btn-primary' onClick={abrirNuevoEvento}>
              <i className='bi bi-plus-lg me-2' aria-hidden='true' />
              Nuevo evento
            </button>
            <button type='button' className='btn btn-outline-primary' onClick={() => abrirNuevaAgenda(diaSeleccionado)}>
              <i className='bi bi-calendar-plus me-2' aria-hidden='true' />
              Programar horario
            </button>
          </div>
        )}
      </Cabecera>

      <div className='ei-workspace-tabs' role='tablist' aria-label='Vistas de eventos, agenda y clima'>
        {pestanas.map(([clave, texto, icono]) => (
          <button
            key={clave}
            type='button'
            role='tab'
            aria-selected={vista === clave}
            className={vista === clave ? 'active' : ''}
            onClick={() => setVista(clave)}
          >
            <i className={'bi bi-' + icono + ' me-2'} aria-hidden='true' />
            {texto}
          </button>
        ))}
      </div>

      {vista === 'eventos' && <EventosComponente />}
      {vista === 'clima' && staff && <ClimaComponente />}
      {vista === 'agenda_avanzada' && staff && <OperacionComponente service='agenda' />}

      {vista === 'calendario' && (
        <>
          {aviso && (
            <div className='alert alert-success alert-dismissible' role='status'>
              {aviso}
              <button type='button' className='btn-close' aria-label='Cerrar aviso' onClick={() => setAviso('')} />
            </div>
          )}
          {[errorEventos, agendasConsulta.error, !panelEvento && !panelAgenda && !sesionEditar && !sesionCancelar && error]
            .filter(Boolean)
            .map((msg, i) => (
              <div key={i} className='alert alert-danger' role='alert'>{msg}</div>
            ))}

          <section className='row g-3 mb-4' aria-label='Resumen del mes'>
            <div className='col-6 col-lg-3'>
              <div className='card ei-cal-kpi h-100'>
                <div className='card-body'>
                  <span className='ei-cal-kpi-label'>Sesiones en {MESES[anioMes.mes]}</span>
                  <strong>{kpisMes.sesionesMes}</strong>
                </div>
              </div>
            </div>
            <div className='col-6 col-lg-3'>
              <div className='card ei-cal-kpi h-100'>
                <div className='card-body'>
                  <span className='ei-cal-kpi-label'>Eventos en el mes</span>
                  <strong>{kpisMes.eventosMes}</strong>
                </div>
              </div>
            </div>
            <div className='col-6 col-lg-3'>
              <button
                type='button'
                className={'card ei-cal-kpi ei-cal-kpi-btn h-100 w-100 text-start' + (filtroRapido === 'aire_libre' ? ' is-selected' : '')}
                onClick={() => setFiltroRapido(filtroRapido === 'aire_libre' ? 'todos' : 'aire_libre')}
              >
                <div className='card-body'>
                  <span className='ei-cal-kpi-label'>Al aire libre</span>
                  <strong>{kpisMes.aireLibre}</strong>
                </div>
              </button>
            </div>
            {staff && (
              <div className='col-6 col-lg-3'>
                <button
                  type='button'
                  className={
                    'card ei-cal-kpi ei-cal-kpi-btn h-100 w-100 text-start' +
                    (kpisMes.alertas > 0 ? ' is-alert' : '') +
                    (filtroRapido === 'alerta_clima' ? ' is-selected' : '')
                  }
                  onClick={() => setFiltroRapido(filtroRapido === 'alerta_clima' ? 'todos' : 'alerta_clima')}
                >
                  <div className='card-body'>
                    <span className='ei-cal-kpi-label'>Alertas de clima</span>
                    <strong>{kpisMes.alertas}</strong>
                  </div>
                </button>
              </div>
            )}
          </section>

          <section className='card ei-filter-panel mb-4' aria-label='Filtros del calendario'>
            <div className='card-body'>
              <div className='ei-personal-tabs mb-3' role='group' aria-label='Filtros rápidos del calendario'>
                {[
                  ['todos', 'Todas las sesiones'],
                  ...(staff ? [['mios', 'Solo a mi cargo'], ['alerta_clima', 'Con alerta de clima']] : []),
                  ['aire_libre', 'Al aire libre'],
                ].map(([clave, texto]) => (
                  <button
                    key={clave}
                    type='button'
                    className={'btn btn-sm ' + (filtroRapido === clave ? 'btn-primary' : 'btn-outline-primary')}
                    aria-pressed={filtroRapido === clave}
                    onClick={() => setFiltroRapido(clave)}
                  >
                    {texto}
                  </button>
                ))}
              </div>
              <div className='row g-3 align-items-end'>
                <div className='col-md-5'>
                  <label className='form-label' htmlFor='cal-buscar'>Buscar evento, sede o categoría</label>
                  <input
                    id='cal-buscar'
                    type='search'
                    className='form-control'
                    placeholder='Ej. Congreso, Auditorio…'
                    value={busqueda}
                    onChange={(e) => setBusqueda(e.target.value)}
                  />
                </div>
                <div className='col-md-5'>
                  <label className='form-label' htmlFor='cal-evento'>Filtrar por evento</label>
                  <select
                    id='cal-evento'
                    className='form-select'
                    value={eventoFiltro}
                    onChange={(e) => setEventoFiltro(e.target.value)}
                  >
                    <option value=''>Todos los eventos</option>
                    {opciones(eventos).map((item) => (
                      <option key={item.valor} value={item.valor}>{item.texto}</option>
                    ))}
                  </select>
                </div>
                <div className='col-md-2'>
                  <button
                    type='button'
                    className='btn btn-outline-secondary w-100'
                    disabled={cargando}
                    onClick={() => setRevision((n) => n + 1)}
                  >
                    Actualizar
                  </button>
                </div>
              </div>
            </div>
          </section>

          <div className='ei-calendar-layout'>
            <section className='card ei-calendar-card' aria-label='Calendario mensual'>
              <div className='ei-calendar-toolbar'>
                <div className='d-flex align-items-center gap-2'>
                  <button
                    type='button'
                    className='btn btn-sm btn-outline-secondary'
                    aria-label='Mes anterior'
                    onClick={() => cambiarMes(-1)}
                  >
                    <i className='bi bi-chevron-left' aria-hidden='true' />
                  </button>
                  <h2 className='h4 mb-0 ei-calendar-month'>
                    {MESES[anioMes.mes]} {anioMes.anio}
                  </h2>
                  <button
                    type='button'
                    className='btn btn-sm btn-outline-secondary'
                    aria-label='Mes siguiente'
                    onClick={() => cambiarMes(1)}
                  >
                    <i className='bi bi-chevron-right' aria-hidden='true' />
                  </button>
                </div>
                <div className='d-flex align-items-center gap-2 flex-wrap'>
                  <button type='button' className='btn btn-sm btn-outline-primary' onClick={irAHoy}>
                    Hoy
                  </button>
                  <div className='ei-calendar-legend'>
                    <span><i className='ei-dot is-ok' />Programada</span>
                    <span><i className='ei-dot is-outdoor' />Aire libre / Clima</span>
                    <span><i className='ei-dot is-cancel' />Cancelada</span>
                  </div>
                </div>
              </div>

              {cargando ? (
                <p className='ei-empty' role='status'>Cargando programación del calendario…</p>
              ) : (
                <div className='ei-calendar-grid-wrap'>
                  <div className='ei-calendar-weekdays' aria-hidden='true'>
                    {DIAS_SEMANA.map((dia) => (
                      <div key={dia}>{dia}</div>
                    ))}
                  </div>
                  <div className='ei-calendar-grid' role='grid' aria-label={`${MESES[anioMes.mes]} ${anioMes.anio}`}>
                    {celdas.map((celda) => {
                      const items = sesionesPorDia.get(celda.iso) || [];
                      const esHoy = celda.iso === hoyIso;
                      const seleccionado = celda.iso === diaSeleccionado;
                      const hayAlerta = items.some((s) => s.tieneAlertaClima && s.estadoDisponibilidad !== 'CANCELADO');
                      return (
                        <div
                          key={celda.iso}
                          role='gridcell'
                          tabIndex={0}
                          aria-selected={seleccionado}
                          className={
                            'ei-cal-cell' +
                            (!celda.mesActual ? ' is-outside' : '') +
                            (esHoy ? ' is-today' : '') +
                            (seleccionado ? ' is-selected' : '')
                          }
                          onClick={() => setDiaSeleccionado(celda.iso)}
                          onKeyDown={(e) => {
                            if (e.key === 'Enter' || e.key === ' ') {
                              e.preventDefault();
                              setDiaSeleccionado(celda.iso);
                            }
                          }}
                        >
                          <div className='ei-cal-day-head'>
                            <span className='ei-cal-day-num'>{celda.dia}</span>
                            {hayAlerta && (
                              <i
                                className='bi bi-cloud-lightning-rain-fill text-warning'
                                title='Alerta climática en este día'
                                aria-label='Alerta climática'
                              />
                            )}
                          </div>
                          <div className='ei-cal-events'>
                            {items.slice(0, 3).map((item) => {
                              const clasePill =
                                item.estadoDisponibilidad === 'CANCELADO'
                                  ? 'is-cancelled'
                                  : item.tieneAlertaClima
                                    ? 'is-alert'
                                    : item.alAireLibre
                                      ? 'is-outdoor'
                                      : 'is-normal';
                              return (
                                <button
                                  key={item.id}
                                  type='button'
                                  className={'ei-cal-pill ' + clasePill}
                                  title={`${horaCorta(item.horaInicio)} ${item.evento?.titulo || 'Evento'}`}
                                  onClick={(e) => {
                                    e.stopPropagation();
                                    setDiaSeleccionado(celda.iso);
                                  }}
                                >
                                  <span className='ei-cal-pill-time'>{horaCorta(item.horaInicio)}</span>
                                  <span className='ei-cal-pill-title'>{item.evento?.titulo || 'Evento #' + item.eventoId}</span>
                                </button>
                              );
                            })}
                            {items.length > 3 && (
                              <span className='ei-cal-more'>+{items.length - 3} más</span>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}
            </section>

            <aside className='card ei-calendar-day-panel' aria-label='Agenda del día seleccionado'>
              <div className='card-header ei-profile-card-header'>
                <div>
                  <span className='ei-eyebrow'>Día seleccionado</span>
                  <h2 className='h5 mb-0 text-capitalize'>{fechaLarga(diaSeleccionado)}</h2>
                </div>
                <span className='badge ei-status'>{sesionesDelDia.length}</span>
              </div>
              <div className='card-body'>
                {sesionesDelDia.length === 0 ? (
                  <div className='text-center py-4'>
                    <i className='bi bi-calendar2-check fs-1 text-secondary' aria-hidden='true' />
                    <p className='text-secondary mt-2 mb-3'>No hay sesiones programadas para este día.</p>
                    {staff && (
                      <button
                        type='button'
                        className='btn btn-sm btn-outline-primary'
                        onClick={() => abrirNuevaAgenda(diaSeleccionado)}
                      >
                        <i className='bi bi-plus-lg me-1' aria-hidden='true' />
                        Programar en esta fecha
                      </button>
                    )}
                  </div>
                ) : (
                  <div className='d-flex flex-column gap-3'>
                    {sesionesDelDia.map((sesion) => {
                      const estadoInfo = ESTADO_SESION[sesion.estadoDisponibilidad] || {
                        texto: sesion.estadoDisponibilidad,
                        clase: 'ei-status-neutral',
                      };
                      const puedeGestionar = staff;
                      const evalInfo = sesion.evalClima ? ESTADO_EVAL_CLIMA[sesion.evalClima.estado] : null;
                      return (
                        <article key={sesion.id} className='ei-cal-agenda-item'>
                          <div className='d-flex justify-content-between align-items-start gap-2 mb-1'>
                            <strong className='ei-cal-item-time'>
                              {horaCorta(sesion.horaInicio)} – {horaCorta(sesion.horaFin)}
                            </strong>
                            <span className={'badge ' + estadoInfo.clase}>{estadoInfo.texto}</span>
                          </div>

                          <h3 className='h6 mb-1'>{sesion.evento?.titulo || 'Evento #' + sesion.eventoId}</h3>

                          <div className='ei-cal-item-meta'>
                            {sesion.categoria?.nombre && <span>{sesion.categoria.nombre}</span>}
                            <span>
                              <i className='bi bi-geo-alt me-1' aria-hidden='true' />
                              {sesion.espacio?.nombre || 'Sede por confirmar'}
                            </span>
                            {sesion.alAireLibre && (
                              <span className='badge ei-status-warning'>
                                <i className='bi bi-sun me-1' aria-hidden='true' />
                                Al aire libre
                              </span>
                            )}
                          </div>

                          {staff && (evalInfo || sesion.climaEvento) && (
                            <div
                              className={
                                'ei-cal-climate-box mt-2 ' +
                                (sesion.tieneAlertaClima ? 'is-alert' : 'is-normal')
                              }
                            >
                              <i
                                className={
                                  'bi me-2 ' +
                                  (sesion.tieneAlertaClima ? 'bi-cloud-lightning-rain-fill' : 'bi-cloud-sun')
                                }
                                aria-hidden='true'
                              />
                              <div>
                                <strong>
                                  {evalInfo?.texto || (sesion.climaEvento?.alertaRiesgo ? 'Riesgo climático' : 'Sin alerta')}
                                </strong>
                                {sesion.climaEvento && (
                                  <small className='d-block'>
                                    {sesion.climaEvento.temperatura != null ? `${sesion.climaEvento.temperatura} °C` : ''}
                                    {sesion.climaEvento.probabilidadLluvia != null
                                      ? ` · Lluvia ${sesion.climaEvento.probabilidadLluvia}%`
                                      : ''}
                                    {sesion.climaEvento.condicionClimatica?.nombre
                                      ? ` · ${sesion.climaEvento.condicionClimatica.nombre}`
                                      : ''}
                                  </small>
                                )}
                              </div>
                            </div>
                          )}

                          <div className='ei-actions mt-3'>
                            <Link className='btn btn-sm btn-outline-primary' to={'/eventos/' + sesion.eventoId}>
                              Ver evento
                            </Link>
                            {participa && sesion.estadoDisponibilidad === 'RESERVADO' && !['CANCELADO', 'FINALIZADO'].includes(sesion.evento?.estado) && !sesionFinalizada(sesion) && (
                              <Link className='btn btn-sm btn-primary' to={'/inscripciones?eventoId=' + sesion.eventoId}>
                                Participar
                              </Link>
                            )}
                            {puedeGestionar && sesion.estadoDisponibilidad !== 'CANCELADO' && (
                              <>
                                <button
                                  type='button'
                                  className='btn btn-sm btn-outline-secondary'
                                  disabled={evaluandoId === sesion.id}
                                  onClick={() => evaluarSesion(sesion)}
                                >
                                  <i className='bi bi-cloud-sun me-1' aria-hidden='true' />
                                  {evaluandoId === sesion.id ? 'Evaluando…' : 'Clima'}
                                </button>
                                <button
                                  type='button'
                                  className='btn btn-sm btn-outline-secondary'
                                  onClick={() => abrirEditarSesion(sesion)}
                                >
                                  Reprogramar
                                </button>
                                <button
                                  type='button'
                                  className='btn btn-sm btn-outline-danger'
                                  onClick={() => {
                                    setError('');
                                    setSesionCancelar(sesion);
                                  }}
                                >
                                  Cancelar
                                </button>
                              </>
                            )}
                          </div>
                        </article>
                      );
                    })}
                  </div>
                )}
              </div>
            </aside>
          </div>
        </>
      )}

      <Panel open={panelEvento} title='Nuevo evento' onClose={() => { if (!busy) setPanelEvento(false); }}>
        <form onSubmit={guardarNuevoEvento}>
          <fieldset className='border-0 p-0' disabled={busy}>
            <Campos campos={camposEvento} valor={formEvento} onChange={setFormEvento} />
            {[categoriasConsulta.error, espaciosConsulta.error, organizadoresConsulta.error, error]
              .filter(Boolean)
              .map((msg, i) => (
                <p key={i} className='alert alert-danger mt-3' role='alert'>{msg}</p>
              ))}
            <button className='btn btn-primary mt-3' disabled={busy}>
              {busy ? 'Guardando…' : 'Crear evento'}
            </button>
          </fieldset>
        </form>
      </Panel>

      <Panel open={panelAgenda} title='Programar horario en el calendario' onClose={() => { if (!busy) setPanelAgenda(false); }}>
        <form onSubmit={guardarNuevaAgenda}>
          <fieldset className='border-0 p-0' disabled={busy}>
            <AgendaFields
              fields={camposAgenda}
              value={formAgenda}
              onChange={(value) => {
                setFormAgenda(value);
                setError('');
              }}
              editing={null}
            />
            {error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}
            <button className='btn btn-primary mt-3' disabled={busy || Object.keys(validarAgenda(formAgenda, null)).length > 0}>
              {busy ? 'Programando…' : 'Guardar horario'}
            </button>
          </fieldset>
        </form>
      </Panel>

      <Panel open={Boolean(sesionEditar)} title='Reprogramar sesión' onClose={() => { if (!busy) setSesionEditar(null); }}>
        {sesionEditar && (
          <form onSubmit={guardarCambioSesion}>
            <p className='ei-context mb-3'>
              {sesionEditar.evento?.titulo || 'Evento #' + sesionEditar.eventoId} · {fecha(sesionEditar.fecha)} ({horaCorta(sesionEditar.horaInicio)} – {horaCorta(sesionEditar.horaFin)})
            </p>
            <fieldset className='border-0 p-0' disabled={busy}>
              <Campos
                campos={[
                  campo('fecha', 'Nueva fecha', 'date'),
                  campo('estadoDisponibilidad', 'Estado', 'select', {
                    opciones: states.map((s) => ({ valor: s, texto: ESTADO_SESION[s]?.texto || s })),
                  }),
                  campo('horaInicio', 'Hora de inicio', 'time'),
                  campo('horaFin', 'Hora de cierre', 'time'),
                  campo('motivo', 'Motivo del cambio', 'textarea', { requerido: false, maxLength: 500 }),
                ]}
                valor={formSesion}
                onChange={(v) => {
                  setFormSesion(v);
                  setError('');
                }}
              />
              {error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}
              <div className='ei-actions mt-3'>
                <button className='btn btn-primary' disabled={busy}>
                  {busy ? 'Guardando…' : 'Guardar cambios'}
                </button>
                <button type='button' className='btn btn-outline-secondary' disabled={busy} onClick={() => setSesionEditar(null)}>
                  Volver
                </button>
              </div>
            </fieldset>
          </form>
        )}
      </Panel>

      <Confirmacion
        abierto={Boolean(sesionCancelar)}
        titulo='Cancelar sesión'
        mensaje={`¿Deseas cancelar la sesión de ${sesionCancelar?.evento?.titulo || 'este evento'} del ${fecha(sesionCancelar?.fecha)}? Se notificará a los participantes inscritos.`}
        ocupado={busy}
        error={error}
        onCerrar={() => setSesionCancelar(null)}
        onConfirmar={confirmarCancelacionSesion}
      />
    </main>
  );
}
