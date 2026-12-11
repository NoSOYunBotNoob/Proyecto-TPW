package eventoitch.reportes.dto.response;

/** Unidades explicitas: sesiones distintas y oportunidades sesion/persona. */
public record MetricasSesionesDto(long sesionesProgramadas, long sesionesRealizadas, long sesionesPendientes,
        long asistenciasEsperadas, long asistenciasRegistradas, long ausencias, long asistenciasPendientes,
        long registrosPorRevisar, long registrosHistoricosExcluidos, Double porcentajeAsistencia) {}
