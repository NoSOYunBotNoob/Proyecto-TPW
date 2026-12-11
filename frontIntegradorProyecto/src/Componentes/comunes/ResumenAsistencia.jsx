export default function ResumenAsistencia({ resumen }) {
  if (!resumen) return null
  return <section className='card mb-4' aria-label='Resumen de asistencia'><div className='card-body'>
    <h2 className='h5'>Tu avance de asistencia</h2>
    <p className='mb-2'>{resumen.sesionesAsistidas ?? 0} de {resumen.totalSesiones ?? 0} sesiones asistidas</p>
    <p className='mb-0'>{resumen.cumple ? 'Cumples la asistencia requerida para tu constancia.' : 'Aún no cumples la asistencia requerida para tu constancia.'}</p>
    {Number(resumen.registrosPorRevisar) > 0 && <p className='mt-2 mb-0'>Hay registros de asistencia pendientes de revisión.</p>}
  </div></section>
}
