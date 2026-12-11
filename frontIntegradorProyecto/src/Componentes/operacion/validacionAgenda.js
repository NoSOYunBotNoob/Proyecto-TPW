const formatoLocal = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Mexico_City', year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23',
})
export function momentoLocal() {
  const partes = Object.fromEntries(formatoLocal.formatToParts(new Date()).map(parte => [parte.type, parte.value]))
  const fecha = `${partes.year}-${partes.month}-${partes.day}`, hora = `${partes.hour}:${partes.minute}`
  return { fecha, hora, instante: `${fecha}T${hora}:${partes.second}` }
}

export function sumarDiasIso(iso, dias) {
  if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return ''
  const [y, m, d] = iso.split('-').map(Number)
  const fecha = new Date(Date.UTC(y, m - 1, d + dias))
  return fecha.toISOString().slice(0, 10)
}

export function construirAgendaInicial(fechaBase = '', extras = {}) {
  const ahora = momentoLocal()
  const fechaValida = fechaBase && fechaBase >= ahora.fecha ? fechaBase : ahora.fecha
  const [hh, mm] = ahora.hora.split(':').map(Number)
  let horaInicio = '09:00'
  let horaFin = '11:00'
  let fechaObjetivo = fechaValida
  if (fechaObjetivo === ahora.fecha) {
    const inicioMin = (hh + 1) * 60 + (mm > 0 ? 0 : 0)
    if (inicioMin <= 21 * 60) {
      const hIni = Math.floor(inicioMin / 60)
      const hFin = Math.min(23, hIni + 2)
      horaInicio = `${String(hIni).padStart(2, '0')}:00`
      horaFin = `${String(hFin).padStart(2, '0')}:00`
    } else {
      fechaObjetivo = sumarDiasIso(ahora.fecha, 1)
    }
  }
  const inicioInscripcion = `${ahora.fecha}T${ahora.hora}`
  const finPorDefecto = `${fechaObjetivo}T${horaInicio}`
  const inscripcionFin = finPorDefecto > inicioInscripcion ? finPorDefecto : `${fechaObjetivo}T${horaFin}`
  return {
    fechaInicio: fechaObjetivo,
    fechaFin: fechaObjetivo,
    horaInicio,
    horaFin,
    estadoDisponibilidad: 'RESERVADO',
    publicada: true,
    inscripcionInicio: inicioInscripcion,
    inscripcionFin,
    ...extras,
  }
}

export function normalizarHoraApi(hora) {
  if (!hora) return ''
  const texto = String(hora).trim()
  const partes = texto.split(':')
  if (partes.length < 2) return texto
  return `${partes[0].padStart(2, '0')}:${partes[1].padStart(2, '0')}`
}

export function normalizarFechaHoraApi(valor) {
  if (!valor) return ''
  const texto = String(valor).trim()
  return texto.length >= 16 ? texto.slice(0, 16) : texto
}

export function sesionFinalizada(sesion, momento = momentoLocal().instante) {
  if (!sesion?.fecha || !sesion?.horaFin) return false
  return `${sesion.fecha}T${sesion.horaFin}` <= momento
}

export function agendaFinalizada(agenda, momento = momentoLocal().instante) {
  if (!agenda) return false
  const sesiones = Array.isArray(agenda.sesiones) ? agenda.sesiones.filter(s => !s?.eliminado) : []
  if (sesiones.length > 0) {
    const reservadas = sesiones.filter(s => s.estadoDisponibilidad === 'RESERVADO')
    if (reservadas.length === 0) return true
    return reservadas.every(s => sesionFinalizada(s, momento))
  }
  const fechaCierre = agenda.fechaFinEfectiva || agenda.fechaFin || agenda.fechaInicio
  if (!fechaCierre) return false
  const horaCierre = agenda.horaFin || '23:59:59'
  return `${fechaCierre}T${horaCierre}` <= momento
}

// No bloquear fechas históricas sin cambios al editar una programación existente.
export function validarAgenda(valor, original = null, completo = false) {
  const errores = {}, ahora = momentoLocal()
  const inicio = valor.fecha ?? valor.fechaInicio, fin = valor.fecha ?? valor.fechaFin
  const claves = valor.fecha !== undefined ? ['fecha'] : ['fechaInicio', 'fechaFin']
  for (const clave of claves) {
    if (valor[clave] && valor[clave] < ahora.fecha && valor[clave] !== original?.[clave]) errores[clave] = 'Elige hoy o una fecha posterior.'
    if (completo && !valor[clave]) errores[clave] = 'Selecciona la fecha.'
  }
  if (inicio && fin && fin < inicio) {
    errores.fechaInicio = 'La fecha de inicio debe ser anterior o igual a la fecha de cierre.'
    errores.fechaFin = 'La fecha de cierre debe ser posterior o igual a la fecha de inicio.'
  } else if (inicio && fin && valor.fecha === undefined) {
    const dias = Math.round((Date.parse(`${fin}T00:00:00Z`) - Date.parse(`${inicio}T00:00:00Z`)) / 86400000)
    if (dias >= 366) {
      errores.fechaFin = 'El rango máximo permitido es de 365 días.'
    }
  }
  const horario = hora => { const [h = '00', m = '00', s = '00'] = (hora || '').split(':'); return [h.padStart(2, '0'), m.padStart(2, '0'), s.slice(0, 2).padStart(2, '0')].join(':') }
  if (valor.horaInicio && valor.horaFin && horario(valor.horaFin) <= horario(valor.horaInicio)) {
    errores.horaInicio = 'La hora de inicio debe ser anterior a la hora de cierre.'
    errores.horaFin = 'La hora de cierre debe ser posterior a la hora de inicio, dentro del mismo día.'
  }
  if (inicio === ahora.fecha && valor.horaInicio && horario(valor.horaInicio) < `${ahora.hora}:00` &&
      (inicio !== (original?.fecha ?? original?.fechaInicio) || horario(valor.horaInicio) !== horario(original?.horaInicio))) {
    errores.horaInicio = 'La hora de inicio ya pasó. Elige un horario posterior.'
  }
  for (const clave of ['horaInicio', 'horaFin']) if (completo && !valor[clave]) errores[clave] = 'Selecciona la hora.'
  const esAgendaCompleta = valor.fecha === undefined
  if (esAgendaCompleta && (valor.publicada !== false || valor.inscripcionInicio || valor.inscripcionFin)) {
    if (!valor.inscripcionInicio) errores.inscripcionInicio = 'Indica cuándo se abren las inscripciones.'
    if (!valor.inscripcionFin) errores.inscripcionFin = 'Indica cuándo se cierran las inscripciones.'
    if (valor.inscripcionInicio && valor.inscripcionFin && valor.inscripcionFin <= valor.inscripcionInicio) {
      errores.inscripcionInicio = 'La apertura debe ser anterior al cierre de inscripciones.'
      errores.inscripcionFin = 'El cierre debe ser posterior a la apertura de inscripciones.'
    }
  }
  return errores
}
