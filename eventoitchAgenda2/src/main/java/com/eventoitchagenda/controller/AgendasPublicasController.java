package com.eventoitchagenda.controller;

import java.util.List;
import com.eventoitchagenda.client.CatalogoPublicoClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/publico/agendas")
public class AgendasPublicasController {
    private final CatalogoPublicoClient catalogo;
    @GetMapping
    public List<CatalogoPublicoClient.Agenda> listar(@RequestParam Long eventoId) {
        if (eventoId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"eventoId debe ser positivo");
        try {
            // Una sola seleccion de publicabilidad para listado, detalle y agendas.
            CatalogoPublicoClient.Evento evento = catalogo.obtener(eventoId);
            if (evento == null || !eventoId.equals(evento.id()) || evento.agendas() == null)
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Catalogo publico incompleto");
            return evento.agendas();
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Evento no disponible en el catalogo publico");
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Catalogo publico no disponible");
        }
    }
}
