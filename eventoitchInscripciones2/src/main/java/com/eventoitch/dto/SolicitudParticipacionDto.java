package com.eventoitch.dto;

import java.time.LocalDateTime;
import com.eventoitch.entity.EstadoSolicitudParticipacion;
import com.eventoitch.entity.SolicitudParticipacion;

public record SolicitudParticipacionDto(Long id, Long solicitanteId, Long eventoId, Long agendaId,
        EstadoSolicitudParticipacion estado, LocalDateTime fechaSolicitud, LocalDateTime fechaResolucion,
        Long responsableId, String motivo, Long inscripcionId) {
    public static SolicitudParticipacionDto desde(SolicitudParticipacion solicitud) {
        return new SolicitudParticipacionDto(solicitud.getId(), solicitud.getSolicitanteId(),
                solicitud.getEventoId(), solicitud.getAgendaId(), solicitud.getEstado(),
                solicitud.getFechaSolicitud(), solicitud.getFechaResolucion(), solicitud.getResponsableId(),
                solicitud.getMotivo(), solicitud.getInscripcionId());
    }
}
