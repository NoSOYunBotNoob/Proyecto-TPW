package itch.tpw.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record EventoPublicoDto(Long id, String titulo, String descripcion, Long categoriaId, String categoria,
        Sede sede, String estado, LocalDateTime proximaSesion, List<Agenda> agendas) {
    public record Sede(Long id, String nombre, String ubicacion) {}
    public record Agenda(Long id, String estado, LocalDateTime inscripcionInicio, LocalDateTime inscripcionFin,
            boolean admiteInscripcion, List<Sesion> sesiones) {}
    public record Sesion(Long id, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String estado, Sede sede) {}
    public record Pagina(List<EventoPublicoDto> contenido, int page, int size, long total, String zonaHoraria) {}
}
