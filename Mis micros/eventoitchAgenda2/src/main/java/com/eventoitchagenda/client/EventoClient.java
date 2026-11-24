package com.eventoitchagenda.client;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EventoClient {
    private final EventoApi api;

    public EventoClient(EventoApi api) {
        this.api = api;
    }

    public Evento obtener(Long id) {
        return adaptar(api.obtener(id));
    }

    public List<Evento> listar() {
        List<EventoApi.Respuesta> respuesta = api.listar();
        return respuesta == null ? null : respuesta.stream().map(EventoClient::adaptar).toList();
    }

    private static Evento adaptar(EventoApi.Respuesta respuesta) {
        if (respuesta == null) {
            return null;
        }
        Boolean activo = null;
        if (respuesta.estatus() != null && respuesta.estado() != null && !respuesta.estado().isBlank()) {
            activo = respuesta.estatus() && !"CANCELADO".equals(respuesta.estado());
        }
        return new Evento(respuesta.id(), respuesta.espacioId(), activo, respuesta.titulo());
    }

    public record Evento(Long id, Long espacioId, Boolean activo, String nombre) {
        public Evento(Long id, Long espacioId, Boolean activo) {
            this(id, espacioId, activo, null);
        }
    }
}
