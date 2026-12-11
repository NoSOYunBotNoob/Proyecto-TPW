package com.eventoitch.client;
import java.time.*;
import java.util.List;
import org.springframework.stereotype.Component;
@Component
public class AgendaClient {
    private final AgendaApi api;
    public AgendaClient(AgendaApi api) { this.api = api; }
    public Agenda obtener(Long id) {
        var a = api.obtener(id);
        if (a == null)return null;
        return new Agenda(a.id(), a.eventoId(), a.espacioId(), Boolean.TRUE.equals(a.publicada()),
            a.inscripcionInicio(), a.inscripcionFin(), Boolean.FALSE.equals(a.eliminado()) &&"RESERVADO".equals(a.estadoDisponibilidad()));
    }
    /** Lectura HTTP. Los cerrojos de admisión se mantienen en Inscripciones. */
    public Agenda bloquear(Long id) { return obtener(id); }
    public List<Sesion> sesiones(Long id) {
        var respuesta = api.sesiones(id);
        if (respuesta == null)return null;
        return respuesta.stream().filter(s->"RESERVADO".equals(s.estadoDisponibilidad()))
            .map(s->new Sesion(s.fecha(), s.horaInicio(), s.horaFin())).toList();
    }
    public record Agenda(Long id, Long eventoId, Long espacioId, boolean publicada,
        LocalDateTime inicio, LocalDateTime fin, boolean reservada) {}
    public record Sesion(LocalDate fecha, LocalTime inicio, LocalTime fin) {
        public boolean cruza(Sesion otra) { return fecha.equals(otra.fecha) && inicio.isBefore(otra.fin) && otra.inicio.isBefore(fin); }
    }
}
