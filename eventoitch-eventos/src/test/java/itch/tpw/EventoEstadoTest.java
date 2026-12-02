package itch.tpw;

import feign.FeignException;
import itch.tpw.client.AgendaClient;
import itch.tpw.client.CategoriaClient;
import itch.tpw.client.EspacioClient;
import itch.tpw.entity.Evento;
import itch.tpw.enums.EstadoEvento;
import itch.tpw.repository.EventoRepository;
import itch.tpw.repository.UsuarioConsultaRepository;
import itch.tpw.service.implement.EventoServiceImplement;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventoEstadoTest {
    private final EventoRepository eventos = mock(EventoRepository.class);
    private final AgendaClient agenda = mock(AgendaClient.class);
    private final EventoServiceImplement servicio = new EventoServiceImplement(eventos,
        mock(CategoriaClient.class), agenda, mock(EspacioClient.class), mock(UsuarioConsultaRepository.class));

    @BeforeEach
    void preparar() {
        var evento = new Evento();
        evento.setId(5L);
        when(eventos.bloquear(5L)).thenReturn(Optional.of(evento));
        when(eventos.saveAndFlush(evento)).thenReturn(evento);
    }

    @Test
    void reprogramarEstadoConservaLasReservas() {
        assertEquals(EstadoEvento.REPROGRAMADO, servicio.actualizarEstado(5L, EstadoEvento.REPROGRAMADO).getEstado());
        verifyNoInteractions(agenda);
    }

    @Test
    void cancelacionSeAdministraEnAgenda() {
        var error=assertThrows(ResponseStatusException.class, () -> servicio.actualizarEstado(5L, EstadoEvento.CANCELADO));
        assertEquals(409,error.getStatusCode().value());
        verify(eventos,never()).saveAndFlush(any());
    }

    @Test
    void permiteBajaDelCatalogoConLaProgramacionCancelada() {
        when(agenda.agendas(5L)).thenReturn(java.util.List.of(new AgendaClient.Agenda("CANCELADO")));
        servicio.deleteEvento(5L);
        verify(eventos).saveAndFlush(any());
    }
}