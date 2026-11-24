package com.eventoitchagenda;

import com.eventoitchagenda.client.*;
import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.exception.ApiException;
import com.eventoitchagenda.repository.*;
import com.eventoitchagenda.service.implement.AgendaServiceImp;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=EventoitchAgendaApplication.class,properties={
 "spring.datasource.url=jdbc:h2:mem:agenda_busquedas;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop",
 "eureka.client.enabled=false","app.qr.automatico=false","app.clima.automatico=false","app.notificaciones.automatico=false"})
class AgendaBusquedasTest {
 @Autowired AgendaServiceImp service;@Autowired AgendaRepository agendas;
 @Autowired SesionAgendaRepository sesiones;@Autowired SolicitudQrRepository solicitudes;
 @Autowired WebApplicationContext context;
 @MockitoBean com.eventoitchagenda.repository.InscripcionesAgenda inscripcionesAgenda;
 @MockitoBean CoordinacionAgendaClient coordinacion;
 @MockitoBean EventoClient eventos;@MockitoBean EspacioClient espacios;
 final LocalDate dia=LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(10);
 Long agendaId;
 @BeforeEach void preparar(){
  when(coordinacion.actualizar(anyLong(),any())).thenAnswer(i -> service.actualizar(i.getArgument(0),i.getArgument(1)));
  doAnswer(i -> {service.eliminar(i.getArgument(0)); return null;}).when(coordinacion).eliminar(anyLong());
  when(coordinacion.reprogramar(anyLong(),anyString(),any())).thenAnswer(i ->
      service.reprogramar(i.getArgument(0),LocalDate.parse(i.getArgument(1)),i.getArgument(2)));
  doAnswer(i -> {service.cancelarSesion(i.getArgument(0),LocalDate.parse(i.getArgument(1)));return null;})
      .when(coordinacion).cancelarSesion(anyLong(),anyString());
  doAnswer(i -> {service.cancelarPorEvento(i.getArgument(0));return null;}).when(coordinacion).cancelarEvento(anyLong());
  sesiones.deleteAllInBatch();solicitudes.deleteAllInBatch();agendas.deleteAllInBatch();
  when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L,3L,true,"Taller de Java"));
  when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L,"DISPONIBLE",1,"Aula R1"));
  when(eventos.listar()).thenReturn(List.of(new EventoClient.Evento(1L,3L,true,"Taller de Java")));
  when(espacios.listar()).thenReturn(List.of(new EspacioClient.Espacio(3L,"DISPONIBLE",1,"Aula R1")));
  var d=new AgendaDto();d.setEventoId(1L);d.setEspacioId(3L);d.setFechaInicio(dia);d.setFechaFin(dia.plusDays(1));
  d.setHoraInicio(LocalTime.of(9,0));d.setHoraFin(LocalTime.of(11,0));
  agendaId=service.crear(d).getId();clearInvocations(eventos,espacios);
 }
 @Test void fechaExactaYRangoInclusivo(){
  var f=new AgendaFiltroDto();f.setFecha(dia);assertEquals(1,service.buscar(f).size());
  f.setFecha(dia.plusDays(2));assertTrue(service.buscar(f).isEmpty());
  f.setFecha(null);f.setFechaInicio(dia.plusDays(1));f.setFechaFin(dia.plusDays(3));
  assertEquals(1,service.buscar(f).size());verifyNoInteractions(eventos,espacios);
 }
 @Test void horaPuntualInicioInclusivoFinExclusivo(){
  var f=new AgendaFiltroDto();f.setHora(LocalTime.of(9,0));assertEquals(1,service.buscar(f).size());
  f.setHora(LocalTime.of(11,0));assertTrue(service.buscar(f).isEmpty());
 }
 @Test void rangoDeHorasBuscaInterseccion(){
  var f=new AgendaFiltroDto();f.setHoraInicio(LocalTime.of(10,0));f.setHoraFin(LocalTime.of(12,0));
  assertEquals(1,service.buscar(f).size());
  f.setHoraInicio(LocalTime.of(11,0));assertTrue(service.buscar(f).isEmpty());
 }
 @Test void fechaYHoraDebenCoincidirEnLaMismaSesion(){
  service.reprogramar(agendaId,dia.plusDays(1),new SesionAgendaRequestDto(dia.plusDays(3),LocalTime.of(15,0),LocalTime.of(16,0),null));
  var f=new AgendaFiltroDto();f.setFecha(dia);f.setHora(LocalTime.of(15,30));assertTrue(service.buscar(f).isEmpty());
  f.setFecha(dia.plusDays(3));assertEquals(1,service.buscar(f).size());
 }
 @Test void busquedaFechaUsaReprogramacionFueraDelRangoBase(){
  service.reprogramar(agendaId,dia,new SesionAgendaRequestDto(dia.plusDays(10),LocalTime.of(9,0),LocalTime.of(11,0),null));
  var f=new AgendaFiltroDto();f.setFecha(dia);assertTrue(service.buscar(f).isEmpty());
  f.setFecha(dia.plusDays(10));assertEquals(1,service.buscar(f).size());
 }
 @Test void nombresParcialesSinDistinguirMayusculasYCombinables(){
  var f=new AgendaFiltroDto();f.setNombreEvento(" JAVA ");f.setNombreEspacio("r1");f.setFecha(dia);
  assertEquals(1,service.buscar(f).size());
  f.setNombreEspacio("Auditorio");assertTrue(service.buscar(f).isEmpty());
 }
 @Test void idsYNombresSeCombinanConAnd(){
  var f=new AgendaFiltroDto();f.setEventoId(99L);f.setNombreEvento("Java");
  assertTrue(service.buscar(f).isEmpty());
 }
 @Test void noIncluyeAgendasEliminadas(){
  service.eliminar(agendaId);assertTrue(service.buscar(new AgendaFiltroDto()).isEmpty());
 }
 @Test void rechazaRangosInvertidosYMezclas(){
  var f=new AgendaFiltroDto();f.setFechaInicio(dia.plusDays(1));f.setFechaFin(dia);
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.buscar(f)).getStatus());
  f.setFechaFin(dia.plusDays(2));f.setFecha(dia);
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.buscar(f)).getStatus());
 }
 @Test void validaRangoHorasYNombreVacio(){
  var f=new AgendaFiltroDto();f.setHoraInicio(LocalTime.of(9,0));
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.buscar(f)).getStatus());
  f.setHoraFin(LocalTime.of(11,0));f.setHora(LocalTime.of(10,0));
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.buscar(f)).getStatus());
  var vacio=new AgendaFiltroDto();vacio.setNombreEvento("   ");
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.buscar(vacio)).getStatus());
 }
 @Test void dependenciaCaidaSoloAfectaFiltroPorNombre(){
  var ex=mock(feign.FeignException.class);when(ex.status()).thenReturn(503);when(eventos.listar()).thenThrow(ex);
  assertEquals(1,service.buscar(new AgendaFiltroDto()).size());
  var f=new AgendaFiltroDto();f.setNombreEvento("Java");
  assertEquals(HttpStatus.SERVICE_UNAVAILABLE,assertThrows(ApiException.class,()->service.buscar(f)).getStatus());
 }
 @Test void httpFiltraAperturaYEstadoEnLaMismaSesion()throws Exception{
  var agenda=agendas.findById(agendaId).orElseThrow();
  agenda.setPublicada(true);
  agenda.setInscripcionInicio(LocalDateTime.of(2020,1,1,0,0));
  agenda.setInscripcionFin(LocalDateTime.of(2099,1,1,0,0));
  agendas.saveAndFlush(agenda);
  service.cancelarSesion(agendaId,dia);

  var mvc=MockMvcBuilders.webAppContextSetup(context).build();
  mvc.perform(get("/api/agenda").param("publicada","true").param("inscripcionAbierta","true")
    .param("estadoDisponibilidad","RESERVADO").param("estadoSesion","RESERVADO")
    .param("fecha",dia.plusDays(1).toString()).param("page","0").param("size","1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(agendaId));
  mvc.perform(get("/api/agenda").param("estadoSesion","RESERVADO").param("fecha",dia.toString()))
   .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  mvc.perform(get("/api/agenda").param("inscripcionAbierta","false"))
   .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
 }
 @Test void httpParametrosNuevosYFormatoInvalido()throws Exception{
  var mvc=MockMvcBuilders.webAppContextSetup(context).build();
  mvc.perform(get("/api/agenda").param("fechaInicio",dia.toString()).param("fechaFin",dia.plusDays(1).toString())
   .param("horaInicio","10:00:00").param("horaFin","12:00:00").param("nombreEvento","java").param("nombreEspacio","R1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(agendaId));
  mvc.perform(get("/api/agenda").param("fecha","incorrecta")).andExpect(status().isBadRequest());
 }
 @Test void exponeElRangoReservadoEnElFormatoDeAsistencia() throws Exception {
  MockMvcBuilders.webAppContextSetup(context).build()
      .perform(get("/api/agenda/evento/1"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].idEvento").value(1))
      .andExpect(jsonPath("$[0].fechaInicio").value(dia.toString()))
      .andExpect(jsonPath("$[0].fechaFin").value(dia.plusDays(1).toString()))
      .andExpect(jsonPath("$[0].estadoDisponibilidad").value("RESERVADO"));
 }

}

