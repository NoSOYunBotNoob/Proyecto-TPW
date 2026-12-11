package com.eventoitchqr.client;
import org.springframework.stereotype.Component;
@Component
public class EventoClient {
    private final EventoApi api;
    public EventoClient(EventoApi api) { this.api = api; }
    public Evento obtener(Long id) {
        EventoApi.Respuesta respuesta = api.obtener(id);
        if (respuesta == null)return null;
        Boolean activo = respuesta.estatus() == null || respuesta.estado() == null?null:
            respuesta.estatus() && !"CANCELADO".equals(respuesta.estado()) && !"FINALIZADO".equals(respuesta.estado());
        return new Evento(respuesta.id(), activo);
    }
    public record Evento(Long id, Boolean activo) {}

    public Long organizadorId(Long eventoId) {
        EventoApi.AccesoEvento evento = api.accesoEvento(eventoId);
        return evento == null ? null : evento.organizadorId();
    }
}
