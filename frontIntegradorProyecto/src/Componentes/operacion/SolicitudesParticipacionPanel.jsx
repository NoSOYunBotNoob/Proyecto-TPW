import { useState } from 'react'
import { useEventos } from '../comunes/EventosStore'
import useConsulta from '../comunes/useConsulta'
import Tabla from '../comunes/TablaDatos'
import Panel from '../comunes/PanelLateral'
import AgendaSchedule from './AgendaSchedule'
import { fecha, lista, opciones } from '../comunes/formatos'
import { datos } from '../../services/DominioService'
import { obtenerMensajeError, tieneRol } from '../../services/SesionService'

const ESTADOS = [
  { valor: '', texto: 'Todos los estados' },
  { valor: 'PENDIENTE', texto: 'Pendiente' },
  { valor: 'APROBADA', texto: 'Aprobada' },
  { valor: 'RECHAZADA', texto: 'Rechazada' },
  { valor: 'CANCELADA', texto: 'Cancelada' },
]

const ETIQUETA_ESTADO = {
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
  CANCELADA: 'Cancelada',
}

export default function SolicitudesParticipacionPanel({ initialEventoId = '' }) {
  const { eventos, gestiona } = useEventos()
  const admin = tieneRol('ROLE_ADMINISTRADOR')
  const usuarios = useConsulta('usuarios', admin ? '/api/usuarios' : null)
  const gestionables = eventos.filter((e) => gestiona(e.id))
  const nombreSolicitante = (id) => {
    const persona = lista(usuarios.datos).find((u) => String(u.usuarioId) === String(id))
    return persona ? [persona.nombre, persona.apellidos].filter(Boolean).join(' ') : 'Participante #' + id
  }
  const [eventoId, setEventoId] = useState(initialEventoId)
  const [estado, setEstado] = useState('PENDIENTE')
  const [revision, setRevision] = useState(0)
  const [decision, setDecision] = useState(null)
  const [motivo, setMotivo] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [aviso, setAviso] = useState('')

  const eventoActivo = eventoId || (gestionables[0]?.id ? String(gestionables[0].id) : '')
  const query = new URLSearchParams({ page: '0', size: '100', ...(estado ? { estado } : {}) }).toString()
  const consulta = useConsulta(
    'inscripciones',
    eventoActivo ? '/api/inscripciones/solicitudes-participacion/evento/' + eventoActivo + '?' + query : null,
    revision,
  )

  async function resolver(event) {
    event.preventDefault()
    if (busy || !decision) return
    setBusy(true)
    setError('')
    setAviso('')
    try {
      const resultado = await datos(
        'inscripciones',
        '/api/inscripciones/solicitudes-participacion/' + decision.solicitud.id + '/decision',
        {
          method: 'PUT',
          body: {
            aprobar: decision.aprobar,
            motivo: motivo.trim() || null,
          },
        },
      )
      setDecision(null)
      setMotivo('')
      setRevision((n) => n + 1)
      setAviso(
        decision.aprobar
          ? resultado?.inscripcionId
            ? 'Solicitud aprobada. Se generó la inscripción #' + resultado.inscripcionId + '.'
            : 'Solicitud aprobada.'
          : 'Solicitud rechazada.',
      )
    } catch (fallo) {
      setError(obtenerMensajeError(fallo))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section aria-label='Solicitudes de participación'>
      <div className='card mb-3'>
        <div className='card-body row g-3 align-items-end'>
          <div className='col-md-6'>
            <label className='form-label' htmlFor='solicitudes-evento'>Evento a cargo</label>
            <select
              id='solicitudes-evento'
              className='form-select'
              value={eventoActivo}
              onChange={(event) => {
                setEventoId(event.target.value)
                setError('')
                setAviso('')
              }}
            >
              {!gestionables.length && <option value=''>Sin eventos a cargo</option>}
              {opciones(gestionables).map((item) => (
                <option key={item.valor} value={item.valor}>{item.texto}</option>
              ))}
            </select>
          </div>
          <div className='col-md-4'>
            <label className='form-label' htmlFor='solicitudes-estado'>Estado</label>
            <select
              id='solicitudes-estado'
              className='form-select'
              value={estado}
              onChange={(event) => setEstado(event.target.value)}
            >
              {ESTADOS.map((item) => (
                <option key={item.valor} value={item.valor}>{item.texto}</option>
              ))}
            </select>
          </div>
          <div className='col-md-2'>
            <button
              type='button'
              className='btn btn-outline-secondary w-100'
              disabled={!eventoActivo || consulta.cargando}
              onClick={() => setRevision((n) => n + 1)}
            >
              Actualizar
            </button>
          </div>
        </div>
      </div>

      {aviso && <p className='alert alert-success' role='status'>{aviso}</p>}
      {[consulta.error, !decision && error].filter(Boolean).map((mensaje, index) => (
        <p key={index} className='alert alert-danger' role='alert'>{mensaje}</p>
      ))}

      {!eventoActivo ? (
        <p className='alert alert-info'>No hay eventos a tu cargo para consultar solicitudes de participación.</p>
      ) : consulta.cargando ? (
        <p role='status'>Cargando solicitudes de participación…</p>
      ) : (
        <Tabla
          filas={lista(consulta.datos)}
          columnas={[
            {
              clave: 'solicitanteId',
              titulo: 'Solicitante',
              render: (row) => nombreSolicitante(row.solicitanteId),
            },
            {
              clave: 'agendaId',
              titulo: 'Horario',
              render: (row) => <AgendaSchedule id={row.agendaId} />,
            },
            {
              clave: 'fechaSolicitud',
              titulo: 'Solicitada',
              render: (row) => fecha(row.fechaSolicitud),
            },
            {
              clave: 'estado',
              titulo: 'Estado',
              render: (row) => (
                <span className={'badge ' + (row.estado === 'RECHAZADA' || row.estado === 'CANCELADA' ? 'ei-status-danger' : 'ei-status')}>
                  {ETIQUETA_ESTADO[row.estado] || row.estado}
                </span>
              ),
            },
            {
              clave: 'motivo',
              titulo: 'Detalle',
              render: (row) => row.inscripcionId
                ? 'Inscripción #' + row.inscripcionId + (row.motivo ? ' · ' + row.motivo : '')
                : row.motivo || '—',
            },
          ]}
          acciones={(row) => row.estado === 'PENDIENTE' && (
            <>
              <button
                className='btn btn-sm btn-primary'
                onClick={() => {
                  setDecision({ solicitud: row, aprobar: true })
                  setMotivo('')
                  setError('')
                }}
              >
                Aprobar
              </button>
              <button
                className='btn btn-sm btn-outline-danger'
                onClick={() => {
                  setDecision({ solicitud: row, aprobar: false })
                  setMotivo('')
                  setError('')
                }}
              >
                Rechazar
              </button>
            </>
          )}
        />
      )}

      <Panel
        open={Boolean(decision)}
        title={decision?.aprobar ? 'Aprobar solicitud de participación' : 'Rechazar solicitud de participación'}
        onClose={() => { if (!busy) setDecision(null) }}
      >
        {decision && (
          <form onSubmit={resolver}>
            <p>
              {decision.aprobar
                ? 'Al aprobar se revalidarán elegibilidad, horario y cupo; si no hay lugares disponibles, pasará a lista de espera.'
                : 'La solicitud quedará marcada como rechazada y no se creará inscripción.'}
            </p>
            <label className='form-label' htmlFor='solicitud-motivo'>Motivo u observación (opcional)</label>
            <textarea
              id='solicitud-motivo'
              className='form-control'
              maxLength='500'
              rows='3'
              value={motivo}
              disabled={busy}
              onChange={(event) => setMotivo(event.target.value)}
            />
            {error && <p className='alert alert-danger mt-3' role='alert'>{error}</p>}
            <div className='ei-actions mt-3'>
              <button className={decision.aprobar ? 'btn btn-primary' : 'btn btn-danger'} disabled={busy}>
                {busy ? 'Procesando…' : decision.aprobar ? 'Confirmar aprobación' : 'Confirmar rechazo'}
              </button>
              <button type='button' className='btn btn-outline-secondary' disabled={busy} onClick={() => setDecision(null)}>
                Volver
              </button>
            </div>
          </form>
        )}
      </Panel>
    </section>
  )
}
