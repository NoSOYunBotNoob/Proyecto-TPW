package com.eventoitchagenda;

import com.eventoitchagenda.client.*;
import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.*;
import com.eventoitchagenda.service.implement.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(classes=EventoitchAgendaApplication.class,properties={
 "spring.datasource.url=jdbc:h2:mem:agenda_clima;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop",
 "eureka.client.enabled=false","app.qr.automatico=false","app.clima.automatico=false","app.notificaciones.automatico=false"})
class ClimaNotificacionesTest {
    @Autowired AgendaServiceImp service;
    @Autowired AgendaRepository agendas;
    @Autowired SesionAgendaRepository sesiones;
    @Autowired SolicitudQrRepository solicitudes;
    @Autowired UbicacionClimaRepository ubicaciones;
    @Autowired EvaluacionAgendaRepository evaluaciones;
    @Autowired AvisoAgendaRepository avisos;
    @Autowired DestinatarioAvisoRepository destinatarios;
    @Autowired PlatformTransactionManager manager;
    @MockitoBean EventoClient eventos;
    @MockitoBean EspacioClient espacios;
    @MockitoBean InscripcionesAgenda inscripciones;
    @MockitoBean ContextoEventoClient contexto;
    @MockitoBean ClimaClient clima;
    @MockitoBean CoordinacionAgendaClient coordinacion;
    @MockitoBean AudienciaClient audiencia;
    @MockitoBean NotificacionesClient notificaciones;
    final LocalDate dia=LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(1);

    @BeforeEach void preparar() {
        destinatarios.deleteAll();avisos.deleteAll();evaluaciones.deleteAll();ubicaciones.deleteAll();
        sesiones.deleteAll();solicitudes.deleteAll();agendas.deleteAll();
        when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L,3L,true,"Taller"));
        when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L,"DISPONIBLE",1));
        when(contexto.historial(1L)).thenReturn(new ContextoEventoClient.Evento(1L,"Taller",20L,3L,true,true,"PROGRAMADO"));
        when(coordinacion.reprogramar(anyLong(),anyString(),any())).thenAnswer(i ->
            service.reprogramar(i.getArgument(0),LocalDate.parse(i.getArgument(1)),i.getArgument(2)));
        when(clima.evaluar(any())).thenAnswer(i -> respuesta(i.getArgument(0),true));
    }
    AgendaDto datos(LocalDate inicio,LocalDate fin) {
        var dto=new AgendaDto();dto.setEventoId(1L);dto.setEspacioId(3L);
        dto.setFechaInicio(inicio);dto.setFechaFin(fin);dto.setHoraInicio(LocalTime.of(10,0));dto.setHoraFin(LocalTime.of(11,0));
        return dto;
    }
    void ubicar() {
        var lugar=new UbicacionClima();lugar.espacioId=3L;lugar.latitud=new BigDecimal("17.55");lugar.longitud=new BigDecimal("-99.50");
        ubicaciones.saveAndFlush(lugar);
    }
    EvaluadorClimaAgenda evaluador() {
        return new EvaluadorClimaAgenda(sesiones,agendas,ubicaciones,evaluaciones,contexto,clima,coordinacion,manager,true,48);
    }
    ClimaClient.Respuesta respuesta(ClimaClient.Solicitud s,boolean riesgo) {
        var ahora=LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        return new ClimaClient.Respuesta(100L,s.eventoId(),s.sesionId(),s.revision(),s.inicio(),s.fin(),s.zonaHoraria(),
            riesgo,"Tormenta pronosticada",ahora,ahora.plusMinutes(15));
    }

    @Test void riesgoDelPrimerDiaNoCancelaLaSesionDelDiaSiguiente() {
        ubicar();
        var agenda=service.crear(datos(dia,dia.plusDays(1)));
        var resultado=evaluador().evaluar(agenda.getSesiones().getFirst().id(),true);
        assertEquals("POSPUESTA",resultado.estado);
        assertTrue(service.sesionesEvento(1L,dia).isEmpty());
        assertEquals(1,service.sesionesEvento(1L,dia.plusDays(1)).size());
        assertEquals(1,avisos.count());
        assertEquals("CLIMA",avisos.findAll().getFirst().tipoCodigo);
    }

    @Test void climaCaidoConservaLaReservaYRegistraElReintento() {
        ubicar();
        var agenda=service.crear(datos(dia,dia));
        doThrow(new IllegalStateException("Proveedor caido")).when(clima).evaluar(any());
        var resultado=evaluador().evaluar(agenda.getSesiones().getFirst().id(),true);
        assertEquals("ERROR",resultado.estado);
        assertEquals(1,service.sesionesEvento(1L,dia).size());
        assertEquals(0,avisos.count());
        assertNotNull(resultado.proximoIntento);
    }

    @Test void unaRespuestaAntiguaNoPosponeUnHorarioNuevo() {
        ubicar();
        var agenda=service.crear(datos(dia,dia));
        doAnswer(i -> {
            ClimaClient.Solicitud solicitud=i.getArgument(0);
            service.reprogramar(agenda.getId(),dia,new SesionAgendaRequestDto(dia.plusDays(2),LocalTime.of(10,0),LocalTime.of(11,0),null));
            return respuesta(solicitud,true);
        }).when(clima).evaluar(any());
        var resultado=evaluador().evaluar(agenda.getSesiones().getFirst().id(),true);
        assertEquals("OBSOLETA",resultado.estado);
        verifyNoInteractions(coordinacion);
        assertEquals(1,service.sesionesEvento(1L,dia.plusDays(2)).size());
    }

    @Test void eventoBajoTechoNoSePosponePorClima() {
        var agenda=service.crear(datos(dia,dia));
        when(contexto.historial(1L)).thenReturn(new ContextoEventoClient.Evento(1L,"Taller",20L,3L,false,true,"PROGRAMADO"));
        assertEquals("OMITIDA",evaluador().evaluar(agenda.getSesiones().getFirst().id(),true).estado);
        verifyNoInteractions(clima);
    }

    @Test void ubicacionFaltanteQuedaVisibleSinInventarCoordenadas() {
        var agenda=service.crear(datos(dia,dia));
        assertEquals("FALTA_UBICACION",evaluador().evaluar(agenda.getSesiones().getFirst().id(),true).estado);
        verifyNoInteractions(clima);
        assertEquals(1,service.sesionesEvento(1L,dia).size());
    }

    @Test void reintentarElMismoCambioNoCreaDosAvisos() {
        var agenda=service.crear(datos(dia,dia));
        var cambio=new SesionAgendaRequestDto(dia.plusDays(1),LocalTime.of(10,0),LocalTime.of(11,0),null);
        service.reprogramar(agenda.getId(),dia,cambio);
        service.reprogramar(agenda.getId(),dia,cambio);
        assertEquals(1,avisos.count());
    }

    @Test void iniciadaSinInscripcionesSePuedeReprogramarConConfirmacionDelCoordinador() {
        var agenda=service.crear(datos(dia,dia));
        var sesion=sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId()).getFirst();
        sesion.setFecha(dia.minusDays(2));sesiones.saveAndFlush(sesion);
        var cambio=new SesionAgendaRequestDto(dia.plusDays(1),LocalTime.of(13,0),LocalTime.of(14,0),EstadoDisponibilidad.RESERVADO);
        var resultado=service.reprogramarVerificada(agenda.getId(),dia,cambio,true);
        assertEquals(dia.plusDays(1),resultado.fecha());
        assertEquals(LocalTime.of(13,0),resultado.horaInicio());
        assertEquals(1,avisos.count());
    }

    @Test void iniciadaConHistorialOConfirmacionAusenteNoSeReprograma() {
        var agenda=service.crear(datos(dia,dia));
        var sesion=sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId()).getFirst();
        sesion.setFecha(dia.minusDays(2));sesiones.saveAndFlush(sesion);
        var cambio=new SesionAgendaRequestDto(dia.plusDays(1),LocalTime.of(13,0),LocalTime.of(14,0),EstadoDisponibilidad.RESERVADO);
        assertThrows(com.eventoitchagenda.exception.ApiException.class,()->service.reprogramar(agenda.getId(),dia,cambio));
        assertEquals(dia.minusDays(2),service.sesiones(agenda.getId()).getFirst().fecha());
        assertEquals(0,avisos.count());
    }

    @Test void notificacionesCaidasConservanLaColaYLaClaveDeEntrega() {
        var agenda=service.crear(datos(dia,dia));
        service.cancelarSesion(agenda.getId(),dia);
        when(audiencia.listar(agenda.getId())).thenReturn(List.of(
            new AudienciaClient.Inscripcion(2L,"INSCRITO",false),
            new AudienciaClient.Inscripcion(3L,"EN_LISTA_ESPERA",false),
            new AudienciaClient.Inscripcion(4L,"CANCELADO",false)));
        var intentos=new ArrayList<String>();
        when(notificaciones.entregar(any())).thenAnswer(i -> {
            NotificacionesClient.Solicitud solicitud=i.getArgument(0);
            intentos.add(solicitud.clave());
            if(intentos.size()==1)throw new IllegalStateException("Respuesta perdida");
            return new NotificacionesClient.Respuesta(100L,solicitud.clave());
        });
        var worker=new PublicadorAvisos(avisos,destinatarios,audiencia,contexto,notificaciones,manager);
        worker.publicar();
        var aviso=avisos.findAll().getFirst();
        assertFalse(aviso.completado);
        assertEquals(1,aviso.intentos);
        aviso.proximoIntento=LocalDateTime.now().minusDays(1);avisos.saveAndFlush(aviso);
        worker.publicar();
        assertEquals(intentos.get(0),intentos.get(1));
        assertTrue(avisos.findById(aviso.id).orElseThrow().completado);
        assertEquals(3,destinatarios.count());
    }

    @Test void unCambioQueFallaNoDejaNotificacionesPendientes() {
        var agenda=service.crear(datos(dia,dia));
        service.crear(datos(dia.plusDays(1),dia.plusDays(1)));
        assertThrows(com.eventoitchagenda.exception.ApiException.class,()->service.reprogramar(agenda.getId(),dia,
            new SesionAgendaRequestDto(dia.plusDays(1),LocalTime.of(10,0),LocalTime.of(11,0),null)));
        assertEquals(0,avisos.count());
        assertEquals(1,service.sesionesEvento(1L,dia).size());
    }
}
