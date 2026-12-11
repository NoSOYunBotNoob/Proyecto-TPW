import http from './HttpClient'

const REST_API_BASE_URL = '/reportes/api/reportes'

function parametros(filtros) {
  return Object.fromEntries(Object.entries(filtros).filter(([, valor]) => valor !== ''))
}

export const getReporte = (tipo, filtros, estudianteId) => {
  const ruta = tipo === 'participacion' ? `estudiantes/${estudianteId}/participacion` : tipo
  return http.get(`${REST_API_BASE_URL}/${ruta}`, { params: parametros(filtros) })
}

export const getReportePdf = (tipo, filtros, estudianteId) => {
  const ruta = tipo === 'participacion' ? `estudiantes/${estudianteId}/participacion/pdf` : `${tipo}/pdf`
  return http.get(`${REST_API_BASE_URL}/${ruta}`, {
    params: parametros(filtros),
    responseType: 'blob',
  })
}
