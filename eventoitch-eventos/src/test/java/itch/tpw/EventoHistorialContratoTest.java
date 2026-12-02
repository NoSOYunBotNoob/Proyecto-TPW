package itch.tpw;
import itch.tpw.controller.EventoController;
import itch.tpw.entity.Evento;
import itch.tpw.repository.EventoRepository;
import itch.tpw.service.EventoService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class EventoHistorialContratoTest {
    @Test void notificacionesPuedeConsultarElOrganizadorDeUnEventoDadoDeBaja() throws Exception {
        var repository=mock(EventoRepository.class);
        var evento=new Evento();evento.setId(1L);evento.setTitulo("Taller");evento.setOrganizadorId(20L);
        evento.setEspacioId(3L);evento.setEsAlAireLibre(true);evento.setEstatus(false);
        when(repository.findById(1L)).thenReturn(Optional.of(evento));
        MockMvcBuilders.standaloneSetup(new EventoController(mock(EventoService.class),repository)).build()
            .perform(get("/api/evento/1/historial"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.organizadorId").value(20))
            .andExpect(jsonPath("$.esAlAireLibre").value(true)).andExpect(jsonPath("$.estatus").value(false));
    }
}
