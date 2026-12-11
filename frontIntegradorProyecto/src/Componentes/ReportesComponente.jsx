import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useEventos } from './comunes/EventosStore';
import useConsulta from './comunes/useConsulta';
import { lista } from './comunes/formatos';
import { getReporte, getReportePdf } from '../services/ReporteService';
import { obtenerIdentidad, obtenerMensajeError, tieneRol } from '../services/SesionService';

const opciones = [{
  valor: 'eventos',
  texto: 'Eventos',
  lista: 'eventos',
  columnas: [['eventoId', 'ID'], ['titulo', 'Evento'], ['estado', 'Estado'], ['categoria', 'Categoría'], ['cupoMaximo', 'Cupo']]
}, {
  valor: 'inscripciones',
  texto: 'Inscripciones',
  lista: 'eventos',
  columnas: [['eventoId', 'ID'], ['evento', 'Evento'], ['inscripciones', 'Inscripciones'], ['activas', 'Activas'], ['canceladas', 'Canceladas'], ['enListaEspera', 'Lista de espera'], ['porcentajeOcupacion', 'Ocupación %']]
}, {
  valor: 'asistencia',
  texto: 'Asistencia',
  lista: 'eventos',
  columnas: [['eventoId', 'ID'], ['evento', 'Evento'], ['inscritosConfirmados', 'Confirmados'], ['asistentes', 'Asistentes'], ['ausentes', 'Ausentes'], ['porcentajeAsistencia', 'Asistencia %']]
}, {
  valor: 'categorias',
  texto: 'Categorías',
  lista: 'categorias',
  columnas: [['categoriaId', 'ID'], ['categoria', 'Categoría'], ['eventos', 'Eventos'], ['inscripciones', 'Inscripciones'], ['asistentes', 'Asistentes'], ['porcentajeAsistencia', 'Asistencia %']]
}, {
  valor: 'espacios',
  texto: 'Espacios',
  lista: 'espacios',
  columnas: [['espacioId', 'ID'], ['espacio', 'Espacio'], ['tipo', 'Tipo'], ['capacidad', 'Capacidad'], ['eventos', 'Eventos'], ['sesiones', 'Sesiones'], ['porcentajeUtilizacion', 'Utilización %']]
}, {
  valor: 'participacion',
  texto: 'Participación por estudiante',
  lista: 'eventos',
  columnas: [['eventoId', 'ID'], ['evento', 'Evento'], ['estadoInscripcion', 'Inscripción'], ['fechaInscripcion', 'Fecha'], ['asistio', 'Asistió'], ['registrosAsistencia', 'Registros']]
}];

const filtrosIniciales = {
  fechaInicio: '',
  fechaFin: '',
  eventoId: '',
  categoriaId: '',
  espacioId: '',
  estadoEvento: '',
  estadoInscripcion: ''
};

const PALETA_GRAFICAS = ['#244c42', '#4c8c74', '#86b08e', '#d97706', '#c2410c', '#64748b'];

function etiqueta(texto) {
  if (/^[A-Z0-9_]+$/.test(texto)) {
    const limpio = texto.replace(/_/g, ' ').toLowerCase();
    return limpio.charAt(0).toUpperCase() + limpio.slice(1);
  }
  return texto.replace(/_/g, ' ').replace(/([a-z0-9])([A-Z])/g, '$1 $2').replace(/^./, letra => letra.toUpperCase());
}

function formatearValor(valor) {
  if (valor == null) return 'Sin dato';
  if (typeof valor === 'boolean') return valor ? 'Sí' : 'No';
  if (typeof valor === 'number') return valor.toLocaleString('es-MX');
  if (typeof valor === 'object') return JSON.stringify(valor);
  return String(valor);
}

function numero(valor) {
  const n = Number(valor);
  return Number.isFinite(n) ? n : 0;
}

function GraficaDona({ titulo, subtitulo, centroValor, centroEtiqueta, segmentos }) {
  const radio = 42;
  const circunferencia = 2 * Math.PI * radio;
  const total = segmentos.reduce((acc, s) => acc + Math.max(0, numero(s.valor)), 0);
  let acumulado = 0;

  return (
    <article className='card ei-chart-card h-100'>
      <div className='card-body'>
        <div className='ei-chart-head'>
          <div>
            <h2 className='h6 mb-0'>{titulo}</h2>
            {subtitulo && <span className='ei-chart-sub'>{subtitulo}</span>}
          </div>
        </div>
        <div className='ei-donut-wrap'>
          <svg className='ei-donut-svg' viewBox='0 0 110 110' role='img' aria-label={titulo}>
            <circle cx='55' cy='55' r={radio} fill='none' stroke='#e7eee9' strokeWidth='14' />
            {total > 0 && segmentos.map((seg, idx) => {
              const val = Math.max(0, numero(seg.valor));
              if (val <= 0) return null;
              const trazo = (val / total) * circunferencia;
              const offset = acumulado;
              acumulado += trazo;
              return (
                <circle
                  key={seg.nombre + idx}
                  cx='55'
                  cy='55'
                  r={radio}
                  fill='none'
                  stroke={seg.color || PALETA_GRAFICAS[idx % PALETA_GRAFICAS.length]}
                  strokeWidth='14'
                  strokeDasharray={`${trazo} ${Math.max(0, circunferencia - trazo)}`}
                  strokeDashoffset={-offset}
                  transform='rotate(-90 55 55)'
                />
              );
            })}
            <text x='55' y='53' textAnchor='middle' className='ei-donut-center-val'>
              {centroValor}
            </text>
            {centroEtiqueta && (
              <text x='55' y='67' textAnchor='middle' className='ei-donut-center-lbl'>
                {centroEtiqueta}
              </text>
            )}
          </svg>
          <ul className='ei-chart-legend'>
            {segmentos.map((seg, idx) => {
              const val = Math.max(0, numero(seg.valor));
              const pct = total > 0 ? Math.round((val / total) * 100) : 0;
              return (
                <li key={seg.nombre + idx}>
                  <span className='ei-legend-label'>
                    <span
                      className='ei-legend-dot'
                      style={{ backgroundColor: seg.color || PALETA_GRAFICAS[idx % PALETA_GRAFICAS.length] }}
                      aria-hidden='true'
                    />
                    <span>{seg.nombre}</span>
                  </span>
                  <span className='ei-legend-val'>
                    {val.toLocaleString('es-MX')}
                    {total > 0 && <small> ({pct}%)</small>}
                  </span>
                </li>
              );
            })}
          </ul>
        </div>
      </div>
    </article>
  );
}

function GraficaBarras({ titulo, subtitulo, items, sufijo = '', maxFijo = null }) {
  const maxValor = maxFijo ?? Math.max(1, ...items.map(i => Math.max(0, numero(i.valor))));

  return (
    <article className='card ei-chart-card h-100'>
      <div className='card-body'>
        <div className='ei-chart-head'>
          <div>
            <h2 className='h6 mb-0'>{titulo}</h2>
            {subtitulo && <span className='ei-chart-sub'>{subtitulo}</span>}
          </div>
        </div>
        {items.length === 0 ? (
          <p className='text-secondary small mb-0'>Sin datos suficientes para graficar.</p>
        ) : (
          <ul className='ei-bar-list'>
            {items.map((item, idx) => {
              const val = Math.max(0, numero(item.valor));
              const ancho = maxValor > 0 ? Math.min(100, (val / maxValor) * 100) : 0;
              return (
                <li key={item.nombre + idx} className='ei-bar-row'>
                  <div className='ei-bar-meta'>
                    <span className='ei-bar-name' title={item.nombre}>{item.nombre}</span>
                    <span className='ei-bar-num'>
                      {val.toLocaleString('es-MX', { maximumFractionDigits: 1 })}{sufijo}
                      {item.detalle && <small> · {item.detalle}</small>}
                    </span>
                  </div>
                  <div className='ei-bar-track'>
                    <div
                      className='ei-bar-fill'
                      style={{
                        width: `${ancho}%`,
                        backgroundColor: item.color || PALETA_GRAFICAS[idx % PALETA_GRAFICAS.length],
                      }}
                    />
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </div>
    </article>
  );
}

function construirVisualizacion(tipo, reporte, filas) {
  if (!reporte) return null;
  const r = reporte.resumen || {};

  if (tipo === 'eventos') {
    const categorias = [...(reporte.eventosPorCategoria || [])]
      .sort((a, b) => numero(b.eventos) - numero(a.eventos))
      .slice(0, 6)
      .map(c => ({ nombre: c.categoria || 'Sin categoría', valor: numero(c.eventos) }));

    return {
      kpis: [
        { clave: 'Total de eventos', valor: numero(r.total) },
        { clave: 'Programados', valor: numero(r.programados) },
        { clave: 'Finalizados', valor: numero(r.finalizados) },
        { clave: 'Cancelados', valor: numero(r.cancelados) },
        { clave: 'En riesgo', valor: numero(r.enRiesgo) },
        { clave: 'Cancelación', valor: `${numero(r.porcentajeCancelacion).toFixed(1)}%` },
      ],
      dona: {
        titulo: 'Distribución por estado',
        subtitulo: 'Estado operativo actual',
        centroValor: numero(r.total).toLocaleString('es-MX'),
        centroEtiqueta: 'Eventos',
        segmentos: [
          { nombre: 'Programados', valor: numero(r.programados), color: '#244c42' },
          { nombre: 'Finalizados', valor: numero(r.finalizados), color: '#4c8c74' },
          { nombre: 'En riesgo', valor: numero(r.enRiesgo), color: '#d97706' },
          { nombre: 'Cancelados', valor: numero(r.cancelados), color: '#dc2626' },
        ],
      },
      barras: {
        titulo: 'Eventos por categoría',
        subtitulo: 'Principales categorías',
        items: categorias,
      },
    };
  }

  if (tipo === 'inscripciones') {
    const porEvento = [...filas]
      .sort((a, b) => numero(b.inscripciones) - numero(a.inscripciones))
      .slice(0, 6)
      .map(f => ({
        nombre: f.evento || 'Evento #' + f.eventoId,
        valor: numero(f.porcentajeOcupacion),
        detalle: `${numero(f.activas)}/${numero(f.cupoMaximo || f.plazasOfertadas)} act.`,
      }));
    const perfiles = Object.entries(r.personasPorPerfil || {}).map(([k, v]) => `${etiqueta(k)}: ${numero(v)}`);

    return {
      kpis: [
        { clave: 'Inscripciones', valor: numero(r.total) },
        { clave: 'Activas', valor: numero(r.activas) },
        { clave: 'Lista de espera', valor: numero(r.enListaEspera) },
        { clave: 'Canceladas', valor: numero(r.canceladas) },
        { clave: 'Personas únicas', valor: numero(r.personasUnicas) },
        { clave: 'Plazas ofertadas', valor: numero(r.plazasOfertadas) },
      ],
      dona: {
        titulo: 'Distribución de inscripciones',
        subtitulo: perfiles.length ? perfiles.join(' · ') : 'Sin perfiles registrados',
        centroValor: numero(r.total).toLocaleString('es-MX'),
        centroEtiqueta: 'Registros',
        segmentos: [
          { nombre: 'Activas', valor: numero(r.activas), color: '#244c42' },
          { nombre: 'Lista de espera', valor: numero(r.enListaEspera), color: '#d97706' },
          { nombre: 'Canceladas', valor: numero(r.canceladas), color: '#dc2626' },
        ],
      },
      barras: {
        titulo: 'Ocupación por evento',
        subtitulo: 'Top eventos por porcentaje de ocupación',
        items: porEvento,
        sufijo: '%',
        maxFijo: 100,
      },
    };
  }

  if (tipo === 'asistencia') {
    const ses = r.sesiones || {};
    const porEvento = [...filas]
      .sort((a, b) => numero(b.porcentajeAsistencia) - numero(a.porcentajeAsistencia))
      .slice(0, 6)
      .map(f => ({
        nombre: f.evento || 'Evento #' + f.eventoId,
        valor: numero(f.porcentajeAsistencia),
        detalle: `${numero(f.asistentes)}/${numero(f.inscritosConfirmados)}`,
      }));

    return {
      kpis: [
        { clave: 'Confirmados', valor: numero(r.inscritosConfirmados) },
        { clave: 'Asistentes', valor: numero(r.asistentes) },
        { clave: 'Ausentes', valor: numero(r.ausentes) },
        { clave: 'Asistencia', valor: `${numero(r.porcentajeAsistencia).toFixed(1)}%` },
        { clave: 'Con QR', valor: numero(r.validacionesQr) },
        { clave: 'Manuales', valor: numero(r.validacionesManuales) },
      ],
      dona: {
        titulo: 'Asistencia global',
        subtitulo: `Sesiones: ${numero(ses.sesionesRealizadas)}/${numero(ses.sesionesProgramadas)} realizadas · QR ${numero(r.validacionesQr)} / Manual ${numero(r.validacionesManuales)}`,
        centroValor: `${numero(r.porcentajeAsistencia).toFixed(0)}%`,
        centroEtiqueta: 'Asistencia',
        segmentos: [
          { nombre: 'Asistentes', valor: numero(r.asistentes), color: '#244c42' },
          { nombre: 'Ausentes', valor: numero(r.ausentes), color: '#dc2626' },
        ],
      },
      barras: {
        titulo: 'Asistencia por evento',
        subtitulo: 'Porcentaje de asistencia confirmada',
        items: porEvento,
        sufijo: '%',
        maxFijo: 100,
      },
    };
  }

  if (tipo === 'categorias') {
    const totalEventos = filas.reduce((acc, f) => acc + numero(f.eventos), 0);
    const totalInscripciones = filas.reduce((acc, f) => acc + numero(f.inscripciones), 0);
    const totalAsistentes = filas.reduce((acc, f) => acc + numero(f.asistentes), 0);
    const promAsistencia = filas.length
      ? filas.reduce((acc, f) => acc + numero(f.porcentajeAsistencia), 0) / filas.length
      : 0;

    return {
      kpis: [
        { clave: 'Categorías', valor: filas.length },
        { clave: 'Eventos', valor: totalEventos },
        { clave: 'Inscripciones', valor: totalInscripciones },
        { clave: 'Asistentes', valor: totalAsistentes },
        { clave: 'Asistencia promedio', valor: `${promAsistencia.toFixed(1)}%` },
      ],
      dona: {
        titulo: 'Eventos por categoría',
        subtitulo: 'Distribución de actividades',
        centroValor: totalEventos.toLocaleString('es-MX'),
        centroEtiqueta: 'Eventos',
        segmentos: [...filas]
          .sort((a, b) => numero(b.eventos) - numero(a.eventos))
          .slice(0, 6)
          .map((f, idx) => ({
            nombre: f.categoria || 'Categoría #' + f.categoriaId,
            valor: numero(f.eventos),
            color: PALETA_GRAFICAS[idx % PALETA_GRAFICAS.length],
          })),
      },
      barras: {
        titulo: 'Inscripciones por categoría',
        subtitulo: 'Participación acumulada',
        items: [...filas]
          .sort((a, b) => numero(b.inscripciones) - numero(a.inscripciones))
          .slice(0, 6)
          .map(f => ({
            nombre: f.categoria || 'Categoría #' + f.categoriaId,
            valor: numero(f.inscripciones),
            detalle: `${numero(f.porcentajeAsistencia).toFixed(0)}% asist.`,
          })),
      },
    };
  }

  if (tipo === 'espacios') {
    const totalSesiones = filas.reduce((acc, f) => acc + numero(f.sesiones), 0);
    const totalAsistencias = filas.reduce((acc, f) => acc + numero(f.asistencias), 0);
    const promUso = filas.length
      ? filas.reduce((acc, f) => acc + numero(f.porcentajeUtilizacion), 0) / filas.length
      : 0;

    return {
      kpis: [
        { clave: 'Espacios', valor: filas.length },
        { clave: 'Sesiones', valor: totalSesiones },
        { clave: 'Asistencias', valor: totalAsistencias },
        { clave: 'Uso promedio', valor: `${promUso.toFixed(1)}%` },
      ],
      dona: {
        titulo: 'Sesiones por espacio',
        subtitulo: 'Carga de programación',
        centroValor: totalSesiones.toLocaleString('es-MX'),
        centroEtiqueta: 'Sesiones',
        segmentos: [...filas]
          .sort((a, b) => numero(b.sesiones) - numero(a.sesiones))
          .slice(0, 6)
          .map((f, idx) => ({
            nombre: f.espacio || 'Espacio #' + f.espacioId,
            valor: numero(f.sesiones),
            color: PALETA_GRAFICAS[idx % PALETA_GRAFICAS.length],
          })),
      },
      barras: {
        titulo: 'Utilización por espacio',
        subtitulo: 'Porcentaje de ocupación',
        items: [...filas]
          .sort((a, b) => numero(b.porcentajeUtilizacion) - numero(a.porcentajeUtilizacion))
          .slice(0, 6)
          .map(f => ({
            nombre: f.espacio || 'Espacio #' + f.espacioId,
            valor: numero(f.porcentajeUtilizacion),
            detalle: `Cap. ${numero(f.capacidad)}`,
          })),
        sufijo: '%',
        maxFijo: 100,
      },
    };
  }

  const ses = r.sesiones || {};
  return {
    kpis: [
      { clave: 'Eventos inscritos', valor: numero(r.eventosInscritos) },
      { clave: 'Asistidos', valor: numero(r.eventosAsistidos) },
      { clave: 'Inasistencias', valor: numero(r.inasistencias) },
      { clave: 'Participación', valor: `${numero(r.porcentajeParticipacion).toFixed(1)}%` },
      { clave: 'Sesiones asistidas', valor: numero(ses.asistenciasRegistradas) },
    ],
    dona: {
      titulo: 'Asistencia a eventos',
      subtitulo: `${reporte.estudiante || 'Participante'} · ID ${reporte.estudianteId}`,
      centroValor: `${numero(r.porcentajeParticipacion).toFixed(0)}%`,
      centroEtiqueta: 'Participación',
      segmentos: [
        { nombre: 'Asistidos', valor: numero(r.eventosAsistidos), color: '#244c42' },
        { nombre: 'Inasistencias', valor: numero(r.inasistencias), color: '#dc2626' },
      ],
    },
    barras: {
      titulo: 'Detalle de sesiones',
      subtitulo: `Programadas: ${numero(ses.sesionesProgramadas)}`,
      items: [
        { nombre: 'Asistencias registradas', valor: numero(ses.asistenciasRegistradas), color: '#244c42' },
        { nombre: 'Ausencias', valor: numero(ses.ausencias), color: '#dc2626' },
        { nombre: 'Pendientes', valor: numero(ses.asistenciasPendientes), color: '#d97706' },
      ],
    },
  };
}

export default function ReportesComponente() {
  const [parametros] = useSearchParams();
  const gestion = tieneRol('ROLE_ADMINISTRADOR', 'ROLE_ORGANIZADOR');
  const soloPropio = !gestion && !tieneRol('ROLE_DOCENTE');
  const opcionesPermitidas = opciones.filter(item => gestion || item.valor === 'participacion' || tieneRol('ROLE_DOCENTE') && item.valor === 'asistencia');
  const [tipo, setTipo] = useState(() => opcionesPermitidas[0]?.valor || 'participacion');
  const [filtros, setFiltros] = useState(() => ({
    ...filtrosIniciales,
    eventoId: parametros.get('eventoId') || ''
  }));
  const [estudianteId, setEstudianteId] = useState(() => soloPropio ? String(obtenerIdentidad().usuarioId) : '');
  const [reporte, setReporte] = useState(null);
  const [consultando, setConsultando] = useState(false);
  const [error, setError] = useState('');
  const opcion = opciones.find(item => item.valor === tipo);

  function actualizarFiltro(event) {
    const { name, value } = event.target;
    setFiltros(actuales => ({ ...actuales, [name]: value }));
  }

  function consultar(event) {
    event.preventDefault();
    setError('');
    setConsultando(true);
    getReporte(tipo, filtros, estudianteId)
      .then(response => setReporte(response.data))
      .catch(requestError => {
        setReporte(null);
        setError(obtenerMensajeError(requestError, 'No fue posible generar el reporte.'));
      })
      .finally(() => setConsultando(false));
  }

  function visualizarPdf() {
    setError('');
    getReportePdf(tipo, filtros, estudianteId).then(response => {
      const url = URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
      window.open(url, '_blank');
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    }).catch(requestError => setError(obtenerMensajeError(requestError, 'No fue posible generar el PDF.')));
  }

  const { eventos } = useEventos();
  const categorias = useConsulta('categorias', tipo !== 'participacion' ? '/api/categoria' : null);
  const espacios = useConsulta('espacios', tipo !== 'participacion' ? '/api/espacio' : null);
  const filas = useMemo(() => (reporte && opcion ? reporte[opcion.lista] || [] : []), [reporte, opcion]);
  const visualizacion = useMemo(() => construirVisualizacion(tipo, reporte, filas), [tipo, reporte, filas]);

  return (
    <main className='ei-main vista-principal'>
      <div className='page-header mb-3'>
        <div>
          <p className='ei-eyebrow mb-1'>Microservicio de reportes</p>
          <h1 className='h2 mb-0'>Reportes operativos</h1>
        </div>
        {reporte && (
          <button className='btn btn-outline-primary' type='button' onClick={visualizarPdf}>
            <i className='bi bi-file-earmark-pdf me-2' />Ver PDF
          </button>
        )}
      </div>

      <form className='card ei-filter-panel ei-report-filters mb-3' onSubmit={consultar}>
        <div className='card-body p-3'>
          <div className='row g-2'>
            <div className='col-md-4 col-lg-2'>
              <label className='form-label small mb-1'>Tipo de reporte</label>
              <select
                className='form-select form-select-sm'
                value={tipo}
                onChange={event => {
                  setTipo(event.target.value);
                  setReporte(null);
                  setError('');
                }}
              >
                {opcionesPermitidas.map(item => (
                  <option key={item.valor} value={item.valor}>{item.texto}</option>
                ))}
              </select>
            </div>
            <div className='col-md-4 col-lg-2'>
              <label className='form-label small mb-1'>Fecha inicial</label>
              <input name='fechaInicio' type='date' className='form-control form-control-sm' value={filtros.fechaInicio} onChange={actualizarFiltro} />
            </div>
            <div className='col-md-4 col-lg-2'>
              <label className='form-label small mb-1'>Fecha final</label>
              <input name='fechaFin' type='date' className='form-control form-control-sm' value={filtros.fechaFin} onChange={actualizarFiltro} />
            </div>
            {tipo === 'participacion' ? (
              <div className='col-md-4 col-lg-3'>
                <label className='form-label small mb-1'>ID del estudiante</label>
                <input
                  type='number'
                  min='1'
                  className='form-control form-control-sm'
                  value={estudianteId}
                  readOnly={soloPropio}
                  onChange={event => setEstudianteId(event.target.value)}
                  required
                />
              </div>
            ) : (
              <>
                <div className='col-md-4 col-lg-2'>
                  <label className='form-label small mb-1'>Evento</label>
                  <select name='eventoId' className='form-select form-select-sm' value={filtros.eventoId} onChange={actualizarFiltro}>
                    <option value=''>Todos</option>
                    {eventos.map(e => <option key={e.id} value={e.id}>{e.titulo}</option>)}
                  </select>
                </div>
                <div className='col-md-4 col-lg-2'>
                  <label className='form-label small mb-1'>Categoría</label>
                  <select name='categoriaId' className='form-select form-select-sm' value={filtros.categoriaId} onChange={actualizarFiltro}>
                    <option value=''>Todas</option>
                    {lista(categorias.datos).map(c => <option key={c.id} value={c.id}>{c.nombre}</option>)}
                  </select>
                </div>
                <div className='col-md-4 col-lg-2'>
                  <label className='form-label small mb-1'>Espacio</label>
                  <select name='espacioId' className='form-select form-select-sm' value={filtros.espacioId} onChange={actualizarFiltro}>
                    <option value=''>Todos</option>
                    {lista(espacios.datos).map(s => <option key={s.id} value={s.id}>{s.nombre}</option>)}
                  </select>
                </div>
              </>
            )}
          </div>
          <div className='ei-report-filter-actions'>
            <button
              type='button'
              className='btn btn-sm btn-outline-secondary'
              onClick={() => {
                setFiltros(filtrosIniciales);
                setEstudianteId(soloPropio ? String(obtenerIdentidad().usuarioId) : '');
                setReporte(null);
                setError('');
              }}
            >
              Limpiar
            </button>
            <button className='btn btn-sm btn-primary' type='submit' disabled={consultando}>
              <i className='bi bi-search me-2' />{consultando ? 'Consultando…' : 'Consultar reporte'}
            </button>
          </div>
        </div>
      </form>

      {[error, categorias.error, espacios.error].filter(Boolean).map((e, i) => (
        <div key={i} className='alert alert-danger py-2' role='alert'>{e}</div>
      ))}

      {reporte && visualizacion && (
        <>
          <section className='ei-kpi-strip mb-3' aria-label='Indicadores clave'>
            {visualizacion.kpis.map(kpi => (
              <div className='ei-kpi-tile' key={kpi.clave}>
                <span>{kpi.clave}</span>
                <strong>{typeof kpi.valor === 'number' ? kpi.valor.toLocaleString('es-MX') : kpi.valor}</strong>
              </div>
            ))}
          </section>

          <section className='row g-3 mb-3' aria-label='Gráficas del reporte'>
            <div className='col-12 col-lg-5'>
              <GraficaDona {...visualizacion.dona} />
            </div>
            <div className='col-12 col-lg-7'>
              <GraficaBarras {...visualizacion.barras} />
            </div>
          </section>

          <section className='card overflow-hidden'>
            <div className='card-header py-2 px-3 d-flex justify-content-between align-items-center'>
              <h2 className='h6 mb-0'>Detalle de {opcion.texto.toLowerCase()}</h2>
              <span className='badge ei-status-neutral'>{filas.length} registro{filas.length === 1 ? '' : 's'}</span>
            </div>
            {filas.length === 0 ? (
              <div className='ei-empty py-4'>El reporte no contiene registros con estos filtros.</div>
            ) : (
              <div className='table-responsive'>
                <table className='table table-sm table-hover tabla-evento mb-0'>
                  <thead>
                    <tr>{opcion.columnas.map(([clave, titulo]) => <th key={clave}>{titulo}</th>)}</tr>
                  </thead>
                  <tbody>
                    {filas.map((fila, indice) => (
                      <tr key={fila.eventoId || fila.categoriaId || fila.espacioId || indice}>
                        {opcion.columnas.map(([clave]) => <td key={clave}>{formatearValor(fila[clave])}</td>)}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </main>
  );
}
