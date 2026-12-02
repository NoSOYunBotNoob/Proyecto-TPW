package itch.tpw;
import itch.tpw.client.*;
import itch.tpw.dto.*;
import itch.tpw.entity.Constancia;
import itch.tpw.repository.*;
import itch.tpw.service.impl.ConstanciaServiceImpl;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConstanciaVigenciaTest {
    private final ConstanciaRepository registros=mock(ConstanciaRepository.class);
    private final AsistenciaClient asistencia=mock(AsistenciaClient.class);
    private final EventoClient eventos=mock(EventoClient.class);
    private final UsuarioClient usuarios=mock(UsuarioClient.class);
    private final RevisionConstanciaRepository revisiones=mock(RevisionConstanciaRepository.class);
    private final ConstanciaServiceImpl servicio=new ConstanciaServiceImpl(registros,asistencia,eventos,usuarios,revisiones);
    private final Constancia documento=new Constancia();

    private ResumenAsistenciaClienteDto resumen(boolean cumple,String huella) {
        var r=new ResumenAsistenciaClienteDto();
        r.setCumple(cumple);
        r.setHuella(huella);
        return r;
    }

    @BeforeEach void preparar() {
        documento.setId(5L);
        documento.setIdEvento(1L);
        documento.setIdEstudiante(2L);
        documento.setEstatus(1);
        documento.setHuellaResumen("a".repeat(64));
        documento.setFolioUnico("ANTERIOR");
        when(registros.findById(5L)).thenReturn(Optional.of(documento));
        when(registros.findByIdEstudianteAndIdEvento(2L,1L)).thenReturn(Optional.of(documento));
        when(registros.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test void constanciaAnteriorSeRevalidaAntesDeDevolverla() {
        when(asistencia.resumen(1L,2L)).thenReturn(resumen(false,"a".repeat(64)));
        var dto=new ConstanciaDto();
        dto.setIdEvento(1L);dto.setIdEstudiante(2L);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->servicio.createConstancia(dto)).getStatusCode().value());
    }

    @Test void pdfSeBloqueaCuandoCambioLaAsistenciaAunqueAunCumpla() {
        when(asistencia.resumen(1L,2L)).thenReturn(resumen(true,"b".repeat(64)));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->servicio.generarPdf(5L)).getStatusCode().value());
    }

    @Test void reemisionConservaRevisionYGeneraOtroFolio() {
        when(asistencia.resumen(1L,2L)).thenReturn(resumen(true,"b".repeat(64)));
        var evento=new EventoClienteDto();
        evento.setTitulo("Taller");
        when(eventos.obtenerEvento(1L)).thenReturn(evento);
        var usuario=new UsuarioClienteDto();usuario.setNombre("Ana");usuario.setApellidos("Lopez");
        when(usuarios.obtenerUsuario(2L)).thenReturn(usuario);
        var dto=new ConstanciaDto();dto.setIdEvento(1L);dto.setIdEstudiante(2L);
        var emitida=servicio.createConstancia(dto);
        assertNotEquals("ANTERIOR",emitida.getFolioUnico());
        verify(revisiones).save(argThat(r -> "ANTERIOR".equals(r.getFolioAnterior())));
        assertEquals("b".repeat(64),documento.getHuellaResumen());
    }

    @Test void listadoExcluyeDocumentosQuePerdieronVigencia() {
        when(registros.findByEstatus(1)).thenReturn(List.of(documento));
        when(asistencia.resumen(1L,2L)).thenReturn(resumen(false,"a".repeat(64)));
        assertTrue(servicio.getAllConstancias().isEmpty());
    }

    @Test void contratoDeEventoAceptaBooleanosYCamposDelProveedor() {
        var mapper=tools.jackson.databind.json.JsonMapper.builder().build();
        var evento=mapper.readValue("""
          {"id":1,"titulo":"Taller","categoriaId":2,"espacioId":3,"organizadorId":4,"estatus":true,"extra":1}
          """,EventoClienteDto.class);
        assertTrue(evento.getEstatus());
        assertEquals(3L,evento.getIdEspacio());
    }
}
