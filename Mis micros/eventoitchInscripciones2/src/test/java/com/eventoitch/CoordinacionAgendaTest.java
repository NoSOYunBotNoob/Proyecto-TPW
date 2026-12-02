package com.eventoitch;
import com.eventoitch.client.*;
import com.eventoitch.controller.CoordinacionAgendaController;
import com.eventoitch.entity.*;
import com.eventoitch.repository.*;
import com.eventoitch.exception.ApiException;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CoordinacionAgendaTest {
    private final CupoEventoRepository cupos=mock(CupoEventoRepository.class);
    private final InscripcionRepository inscripciones=mock(InscripcionRepository.class);
    private final AgendaClient agenda=mock(AgendaClient.class);
    private final AgendaCoordinadaApi cambios=mock(AgendaCoordinadaApi.class);
    private final CoordinacionAgendaController coordinacion=new CoordinacionAgendaController(cupos,inscripciones,agenda,cambios);

    @Test void unCruceDelAlumnoImpideCambiarAgenda() {
        var alumno=new Inscripcion();alumno.setEstudianteId(2L);alumno.setAgendaId(4L);
        var otra=new Inscripcion();otra.setEstudianteId(2L);otra.setAgendaId(9L);
        when(inscripciones.filtrar(null,null,EstadoInscripcion.INSCRITO,4L,Pageable.unpaged())).thenReturn(List.of(alumno));
        when(inscripciones.filtrar(null,2L,EstadoInscripcion.INSCRITO,null,Pageable.unpaged())).thenReturn(List.of(alumno,otra));
        var dia=LocalDate.now().plusDays(10);
        when(agenda.sesiones(9L)).thenReturn(List.of(new AgendaClient.Sesion(dia,LocalTime.of(10,0),LocalTime.of(11,0))));
        var dto=new AgendaCoordinadaApi.CambioSesion(dia,LocalTime.of(10,30),LocalTime.of(11,30),"RESERVADO");
        assertThrows(ApiException.class,()->coordinacion.reprogramar(4L,dia.toString(),dto));
        verify(cupos).bloquear(0L);
        verifyNoInteractions(cambios);
    }

    @Test void cambioSinCrucesSeEnviaDespuesDeAdquirirElCerrojoDeAdmisiones() {
        var dia=LocalDate.now().plusDays(10);
        var dto=new AgendaCoordinadaApi.CambioSesion(dia,LocalTime.of(10,0),LocalTime.of(11,0),"RESERVADO");
        coordinacion.reprogramar(4L,dia.toString(),dto);
        var orden=inOrder(cupos,inscripciones,cambios);
        orden.verify(cupos).asegurar(0L);
        orden.verify(cupos).bloquear(0L);
        orden.verify(inscripciones).existsByAgendaId(4L);
        orden.verify(cambios).reprogramarVerificada(null,true,4L,dia.toString(),dto);
    }

    @Test void historialIncluyendoCanceladasImpideLaExcepcionParaSesionIniciada() {
        var dia=LocalDate.now().plusDays(10);
        var dto=new AgendaCoordinadaApi.CambioSesion(dia,LocalTime.of(10,0),LocalTime.of(11,0),"RESERVADO");
        when(inscripciones.existsByAgendaId(4L)).thenReturn(true);
        coordinacion.reprogramar(4L,dia.toString(),dto);
        verify(cambios).reprogramarVerificada(null,false,4L,dia.toString(),dto);
    }
}
