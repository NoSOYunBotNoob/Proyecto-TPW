package com.eventoitchagenda.mapper;
import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.entity.*;
public final class AgendaMapper {
    private AgendaMapper() {}
    public static AgendaDto toDto(Agenda e) {
        if (e == null)return null;
        var d = new AgendaDto();
        d.setId(e.getId());
        d.setEventoId(e.getEventoId());
        d.setEspacioId(e.getEspacioId());
        d.setFechaInicio(e.getFechaInicio());
        d.setFechaFin(e.getFechaFin());
        d.setHoraInicio(e.getHoraInicio());
        d.setHoraFin(e.getHoraFin());
        d.setPublicada(e.isPublicada());
        d.setInscripcionInicio(e.getInscripcionInicio());
        d.setInscripcionFin(e.getInscripcionFin());
        d.setEstadoDisponibilidad(e.getEstadoDisponibilidad());
        d.setEliminado(e.getEliminado());
        d.setFechaEliminacion(e.getFechaEliminacion());
        return d;
    }
    public static Agenda toEntity(AgendaDto d, Long espacioId) {
        if (d == null)return null;
        return Agenda.builder().id(d.getId()).eventoId(d.getEventoId()).espacioId(espacioId)
            .fechaInicio(d.getFechaInicio()).fechaFin(d.getFechaFin()).horaInicio(d.getHoraInicio()).horaFin(d.getHoraFin())
            .publicada(Boolean.TRUE.equals(d.getPublicada())).inscripcionInicio(d.getInscripcionInicio()).inscripcionFin(d.getInscripcionFin())
            .estadoDisponibilidad(d.getEstadoDisponibilidad()).eliminado(Boolean.TRUE.equals(d.getEliminado())).fechaEliminacion(d.getFechaEliminacion()).build();
    }
    public static SesionAgendaDto sesion(SesionAgenda s) { return new SesionAgendaDto(s.getId(), s.getAgendaId(), s.getEventoId(), s.getEspacioId(), s.getFechaOriginal(), s.getFecha(), s.getHoraInicio(), s.getHoraFin(), s.getEstadoDisponibilidad(), s.isModificada(), s.getRevision()); }
}
