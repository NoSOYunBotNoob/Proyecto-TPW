package itch.tpw;
import itch.tpw.client.*;
import itch.tpw.dto.*;
import itch.tpw.entity.*;
import itch.tpw.repository.*;
import itch.tpw.service.impl.AsistenciaServiceImpl;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AsistenciaSesionesTest {
    private final LocalDate dia=LocalDate.now(ZoneId.of("America/Mexico_City")).minusDays(2);
    private final AsistenciaRepository registros=mock(AsistenciaRepository.class);
    private final InscripcionClient inscripciones=mock(InscripcionClient.class);
    private final AgendaClient agenda=mock(AgendaClient.class);
    private final CorreccionAsistenciaRepository correcciones=mock(CorreccionAsistenciaRepository.class);
    private final AsistenciaServiceImpl servicio=new AsistenciaServiceImpl(registros,inscripciones,agenda,correcciones);

    @BeforeEach void preparar() {
        when(inscripciones.listar(1L,2L)).thenReturn(List.of(new InscripcionClient.Referencia(3L,1L,2L,4L)));
        when(inscripciones.obtenerReferencia(3L)).thenReturn(new InscripcionClient.Referencia(3L,1L,2L,4L));
        when(inscripciones.obtenerInscripcion(3L)).thenReturn(new InscripcionClienteDto(3L,1L,2L,null,"INSCRITO",1,4L));
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of());
        when(registros.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
    }

    private AgendaClient.Sesion sesion(long id,LocalDate fecha,int hora,String estado) {
        return new AgendaClient.Sesion(4L,1L,fecha,LocalTime.of(hora,0),LocalTime.of(hora+1,0),estado,id);
    }
    private Asistencia asistencia(long id,Long sesionId,LocalDate fecha,int hora) {
        var a=new Asistencia(id,3L,1L,2L,fecha,fecha.atTime(hora,15),MetodoValidacion.QR,true,1);
        a.setSesionId(sesionId);
        return a;
    }

    @Test void resumeTodasLasAgendasDelMismoEventoSinPerderAsistencias() {
        when(inscripciones.listar(1L,2L)).thenReturn(List.of(
            new InscripcionClient.Referencia(3L,1L,2L,4L),new InscripcionClient.Referencia(7L,1L,2L,8L)));
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO")));
        when(agenda.sesiones(8L)).thenReturn(List.of(new AgendaClient.Sesion(
            8L,1L,dia,LocalTime.of(12,0),LocalTime.of(13,0),"RESERVADO",9L)));
        var primera=asistencia(10,5L,dia,10);
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(primera));
        var parcial=servicio.getResumen(1L,2L);
        assertEquals(2,parcial.getTotalSesiones());assertEquals(50.0,parcial.getPorcentaje());
        assertFalse(parcial.getCumple());
        var segunda=asistencia(11,9L,dia,12);segunda.setIdInscripcion(7L);
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(primera,segunda));
        var completo=servicio.getResumen(1L,2L);
        assertEquals(2,completo.getSesionesAsistidas());assertEquals(100.0,completo.getPorcentaje());
        assertTrue(completo.getCumple());assertNotEquals(parcial.getHuella(),completo.getHuella());
    }
    @Test void sinInscripcionesActivasRecuperaTodasLasAgendasHistoricas() {
        when(inscripciones.listar(1L,2L)).thenReturn(List.of());
        when(inscripciones.obtenerReferencia(3L)).thenReturn(new InscripcionClient.Referencia(3L,1L,2L,4L));
        when(inscripciones.obtenerReferencia(7L)).thenReturn(new InscripcionClient.Referencia(7L,1L,2L,8L));
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO")));
        when(agenda.sesiones(8L)).thenReturn(List.of(new AgendaClient.Sesion(
            8L,1L,dia,LocalTime.NOON,LocalTime.of(13,0),"RESERVADO",9L)));
        var segunda=asistencia(11,9L,dia,12);segunda.setIdInscripcion(7L);
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(asistencia(10,5L,dia,10),segunda));
        assertTrue(servicio.getResumen(1L,2L).getCumple());
        assertEquals(2,servicio.getResumen(1L,2L).getTotalSesiones());
    }
    @Test void dosSesionesElMismoDiaRequierenDosAsistencias() {
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO"),sesion(6,dia,15,"RESERVADO")));
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(asistencia(10,5L,dia,10)));
        var resumen=servicio.getResumen(1L,2L);
        assertEquals(2,resumen.getTotalSesiones());
        assertEquals(1,resumen.getSesionesAsistidas());
        assertEquals(50.0,resumen.getPorcentaje());
        assertFalse(resumen.getCumple());
    }

    @Test void cancelarLaQuintaSesionDaCienPorCientoYPosponerlaConservaOchenta() {
        var sesiones=new ArrayList<AgendaClient.Sesion>();
        var asistencias=new ArrayList<Asistencia>();
        for(int i=0;i<4;i++){
            sesiones.add(sesion(5+i,dia.minusDays(i),10,"RESERVADO"));
            asistencias.add(asistencia(10+i,5L+i,dia.minusDays(i),10));
        }
        sesiones.add(sesion(9,dia.minusDays(4),10,"CANCELADO"));
        when(agenda.sesiones(4L)).thenReturn(sesiones);
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(asistencias);
        assertEquals(100.0,servicio.getResumen(1L,2L).getPorcentaje());
        assertTrue(servicio.getResumen(1L,2L).getCumple());
        sesiones.set(4,sesion(9,dia.minusDays(4),10,"POSPUESTO"));
        assertEquals(80.0,servicio.getResumen(1L,2L).getPorcentaje());
        assertFalse(servicio.getResumen(1L,2L).getCumple());
    }

    @Test void noCertificaAntesDeTerminarLaProgramacion() {
        var manana=dia.plusDays(4);
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,manana,10,"RESERVADO")));
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(asistencia(10,5L,manana,10)));
        assertFalse(servicio.getResumen(1L,2L).getCumple());
    }

    @Test void noDuplicaUnaAsistenciaHistoricaEnDosSesionesDelMismoDia() {
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO"),sesion(6,dia,15,"RESERVADO")));
        var antigua=asistencia(10,null,dia,10);
        antigua.setFechaHoraEntrada(null);
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(antigua));
        var resumen=servicio.getResumen(1L,2L);
        assertEquals(1,resumen.getRegistrosPorRevisar());
        assertEquals(0,resumen.getSesionesAsistidas());
        assertFalse(resumen.getCumple());
    }

    @Test void reconoceLaAsistenciaHistoricaCuandoLaHoraIdentificaUnaSolaSesion() {
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO"),sesion(6,dia,15,"RESERVADO")));
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1))
            .thenReturn(List.of(asistencia(10,null,dia,15)));
        assertEquals(1,servicio.getResumen(1L,2L).getSesionesAsistidas());
        assertEquals(0,servicio.getResumen(1L,2L).getRegistrosPorRevisar());
    }

    @Test void correccionFueraDelHorarioSeRechazaSinCambiarElRegistro() {
        var a=asistencia(10,5L,dia,10);
        when(registros.findById(10L)).thenReturn(Optional.of(a));
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO")));
        var dto=new AsistenciaDto();
        dto.setMotivoCorreccion("Correccion solicitada por personal");
        dto.setFechaHoraEntrada(dia.atTime(15,0));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->servicio.updateAsistencia(10L,dto)).getStatusCode().value());
        verifyNoInteractions(correcciones);
        assertEquals(dia.atTime(10,15),a.getFechaHoraEntrada());
    }

    @Test void correccionValidaConservaLaAuditoriaYModificaLaHuella() {
        var a=asistencia(10,5L,dia,10);
        when(registros.findById(10L)).thenReturn(Optional.of(a));
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO")));
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(a));
        String anterior=servicio.getResumen(1L,2L).getHuella();
        var dto=new AsistenciaDto();
        dto.setMotivoCorreccion("Se reviso el control del acceso");
        dto.setAsistio(false);
        servicio.updateAsistencia(10L,dto);
        verify(correcciones).save(argThat(c -> c.getAntes().contains("asistio=true")
            && c.getDespues().contains("asistio=false")));
        assertNotEquals(anterior,servicio.getResumen(1L,2L).getHuella());
    }

    @Test void bloquearUnaSesionNoLaEliminaDelTotalRequerido() {
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO"),sesion(6,dia,15,"BLOQUEADO")));
        when(registros.findByIdEventoAndIdEstudianteAndEstatus(1L,2L,1)).thenReturn(List.of(asistencia(10,5L,dia,10)));
        var resumen=servicio.getResumen(1L,2L);
        assertEquals(2,resumen.getTotalSesiones());
        assertEquals(50.0,resumen.getPorcentaje());
        assertFalse(resumen.getCumple());
    }

    @Test void registroManualIdentificaSesionPorSuHora() {
        when(agenda.sesiones(4L)).thenReturn(List.of(sesion(5,dia,10,"RESERVADO"),sesion(6,dia,15,"RESERVADO")));
        var dto=new AsistenciaDto(null,3L,1L,2L,dia,dia.atTime(15,15),MetodoValidacion.MANUAL,true,null);
        var creada=servicio.createAsistencia(dto);
        assertEquals(6L,creada.getSesionId());
        assertTrue(creada.getRegistradaAhora());
    }
}
