package com.eventoitch.mapper;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.entity.Inscripcion;
public final class InscripcionMapper {
    private InscripcionMapper() {}
    public static InscripcionDto toDto(Inscripcion e) {
        if (e == null) return null;
        InscripcionDto d = new InscripcionDto();
        d.setId(e.getId());
        d.setEventoId(e.getEventoId());
        d.setAgendaId(e.getAgendaId());
        d.setEstudianteId(e.getEstudianteId());
        d.setEstado(e.getEstado());
        d.setFechaInscripcion(e.getFechaInscripcion());
        d.setEliminado(e.getEliminado());
        d.setFechaEliminacion(e.getFechaEliminacion());
        return d;
    }
    public static Inscripcion toEntity(InscripcionDto d) {
        if (d == null) return null;
        return Inscripcion.builder().id(d.getId()).eventoId(d.getEventoId()).agendaId(d.getAgendaId()).estudianteId(d.getEstudianteId())
            .estado(d.getEstado()).fechaInscripcion(d.getFechaInscripcion())
            .eliminado(d.getEliminado() == null ? false : d.getEliminado()).fechaEliminacion(d.getFechaEliminacion()).build();
    }
}
