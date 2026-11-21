package com.eventoitch;

import com.eventoitch.client.*;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.entity.*;
import com.eventoitch.exception.ApiException;
import com.eventoitch.repository.*;
import com.eventoitch.service.implement.InscripcionServiceImp;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.*;
import java.util.concurrent.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=EventoitchIncripcionesApplication.class,properties={
 "spring.datasource.url=jdbc:h2:mem:inscripciones_cola;MODE=MySQL;LOCK_TIMEOUT=15000",
 "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.show-sql=false",
 "eureka.client.enabled=false","app.espera.automatica=false","app.notificaciones.automatico=false"})
@org.springframework.security.test.context.support.WithMockUser(roles="ADMIN")
class InscripcionServiceTest {
 @Autowired InscripcionServiceImp service;
 @Autowired InscripcionRepository repository;
 @Autowired CupoEventoRepository cupos;
 @Autowired WebApplicationContext context;
 @MockitoBean EventoClient eventos;@MockitoBean UsuarioClient usuarios;@MockitoBean EspacioClient espacios;
 @MockitoBean AgendaClient agendas;
 @MockitoBean AgendaCoordinadaApi cambios;
 @Autowired com.eventoitch.controller.CoordinacionAgendaController coordinacion;
 @BeforeEach void preparar(){
  var agenda = new AgendaClient.Agenda(10L,1L,3L,true,
      LocalDateTime.of(2020,1,1,0,0),LocalDateTime.of(2099,1,1,0,0),true);
  when(agendas.obtener(10L)).thenReturn(agenda);
  when(agendas.bloquear(10L)).thenReturn(agenda);
  when(agendas.sesiones(10L)).thenReturn(List.of(new AgendaClient.Sesion(
      LocalDate.of(2026,11,8),LocalTime.of(10,0),LocalTime.of(11,0))));
  repository.deleteAllInBatch();cupos.deleteAllInBatch();
  when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L,"DISPONIBLE",1));
  when(usuarios.obtener(anyLong())).thenAnswer(i->new UsuarioClient.Usuario(i.getArgument(0),"ESTUDIANTE",true));
  capacidad(1);
 }
 void capacidad(int n){when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L,3L,true,n));}
 InscripcionDto dto(long estudiante,EstadoInscripcion estado){var d=new InscripcionDto();d.setAgendaId(10L);d.setEstudianteId(estudiante);d.setEstado(estado);return d;}
 InscripcionDto crear(long estudiante){return service.crear(dto(estudiante,null));}
 @Test void rechazaAgendaSinPublicar(){
  when(agendas.bloquear(10L)).thenReturn(new AgendaClient.Agenda(10L,1L,3L,false,null,null,true));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->crear(1)).getStatus());
  assertEquals(0,repository.count());
 }
 @Test void validaCruceConOtroEvento(){
  crear(1);
  var otra = new AgendaClient.Agenda(20L,2L,3L,true,
      LocalDateTime.of(2020,1,1,0,0),LocalDateTime.of(2099,1,1,0,0),true);
  when(eventos.obtener(2L)).thenReturn(new EventoClient.Evento(2L,3L,true,1));
  when(agendas.obtener(20L)).thenReturn(otra);
  when(agendas.bloquear(20L)).thenReturn(otra);
  when(agendas.sesiones(20L)).thenReturn(List.of(new AgendaClient.Sesion(
      LocalDate.of(2026,11,8),LocalTime.of(10,30),LocalTime.of(12,0))));
  var solicitud=dto(1,null);solicitud.setAgendaId(20L);
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.crear(solicitud)).getStatus());
  when(agendas.sesiones(20L)).thenReturn(List.of(new AgendaClient.Sesion(
      LocalDate.of(2026,11,8),LocalTime.of(11,0),LocalTime.of(12,0))));
  assertEquals(2L,service.crear(solicitud).getEventoId());
 }
 @Test void segundaAgendaDelMismoEventoComparteCupoYUnicidad(){
  crear(1);
  var otra = new AgendaClient.Agenda(11L,1L,3L,true,
      LocalDateTime.of(2020,1,1,0,0),LocalDateTime.of(2099,1,1,0,0),true);
  when(agendas.obtener(11L)).thenReturn(otra);
  when(agendas.bloquear(11L)).thenReturn(otra);
  when(agendas.sesiones(11L)).thenReturn(List.of(new AgendaClient.Sesion(
      LocalDate.of(2026,11,8),LocalTime.of(12,0),LocalTime.of(13,0))));
  var repetida=dto(1,null);repetida.setAgendaId(11L);
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.crear(repetida)).getStatus());
  var nueva=dto(2,null);nueva.setAgendaId(11L);
  var creada=service.crear(nueva);
  assertEquals(11L,creada.getAgendaId());
  assertEquals(EstadoInscripcion.EN_LISTA_ESPERA,creada.getEstado());
 }
 @Test void creaConCupo(){assertEquals(EstadoInscripcion.INSCRITO,crear(1).getEstado());}
 @Test void llenoEncolaSinRechazar(){
  crear(1);var espera=crear(2);
  assertEquals(EstadoInscripcion.EN_LISTA_ESPERA,espera.getEstado());assertEquals(1L,espera.getPosicionEspera());
 }
 @Test void treintaConfirmadosYDosEnEsperaPromocionFifo(){
  capacidad(30);
  var ids=new ArrayList<Long>();
  for(long s=1;s<=32;s++)ids.add(crear(s).getId());
  assertEquals(30,service.listar(1L,null,EstadoInscripcion.INSCRITO).size());
  assertEquals(1L,service.obtener(ids.get(30)).getPosicionEspera());
  assertEquals(2L,service.obtener(ids.get(31)).getPosicionEspera());
  service.actualizar(ids.getFirst(),dto(1,EstadoInscripcion.CANCELADO));
  assertEquals(EstadoInscripcion.INSCRITO,service.obtener(ids.get(30)).getEstado());
  assertEquals(1L,service.obtener(ids.get(31)).getPosicionEspera());
  assertEquals(30,service.listar(1L,null,EstadoInscripcion.INSCRITO).size());
 }
 @Test void eliminarConfirmadoTambienPromueve(){
  var a=crear(1);var b=crear(2);service.eliminar(a.getId());
  assertEquals(EstadoInscripcion.INSCRITO,service.obtener(b.getId()).getEstado());
  assertEquals(1,service.listar().size());
 }
 @Test void cancelarEsperandoReordenaSinLiberarOtroCupo(){
  crear(1);var b=crear(2);var d=crear(3);
  service.actualizar(b.getId(),dto(2,EstadoInscripcion.CANCELADO));
  assertEquals(1L,service.obtener(d.getId()).getPosicionEspera());
  assertEquals(EstadoInscripcion.EN_LISTA_ESPERA,service.obtener(d.getId()).getEstado());
 }
 @Test void solicitudRepetidaNoDuplicaNiCambiaPrioridad(){
  crear(1);var b=crear(2);
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->crear(2)).getStatus());
  assertEquals(1L,service.obtener(b.getId()).getPosicionEspera());
 }
 @Test void putInscritoNoPermiteSaltarCola(){
  crear(1);crear(2);var d=crear(3);
  var resultado=service.actualizar(d.getId(),dto(3,EstadoInscripcion.INSCRITO));
  assertEquals(EstadoInscripcion.EN_LISTA_ESPERA,resultado.getEstado());assertEquals(2L,resultado.getPosicionEspera());
 }
 @Test void cancelarYReingresarVaAlFinal(){
  crear(1);var b=crear(2);crear(3);
  service.actualizar(b.getId(),dto(2,EstadoInscripcion.CANCELADO));
  var r=service.actualizar(b.getId(),dto(2,EstadoInscripcion.INSCRITO));
  assertEquals(2L,r.getPosicionEspera());
 }
 @Test void restaurarEliminadoConservaIdPeroNoPrioridadVieja(){
  crear(1);var b=crear(2);service.eliminar(b.getId());crear(3);
  var restaurada=crear(2);
  assertEquals(b.getId(),restaurada.getId());assertEquals(2L,restaurada.getPosicionEspera());
 }
 @Test void cancelaYDejaLaPromocionPendienteCuandoElCatalogoFalla(){
  var a=crear(1);var b=crear(2);
  var ex=mock(feign.FeignException.class);when(ex.status()).thenReturn(503);
  when(eventos.obtener(1L)).thenThrow(ex);
  service.actualizar(a.getId(),dto(1,EstadoInscripcion.CANCELADO));
  assertEquals(EstadoInscripcion.CANCELADO,service.obtener(a.getId()).getEstado());
  assertEquals(EstadoInscripcion.EN_LISTA_ESPERA,service.obtener(b.getId()).getEstado());
  doReturn(new EventoClient.Evento(1L,3L,true,1)).when(eventos).obtener(1L);
  service.conciliar(1L);
  assertEquals(EstadoInscripcion.INSCRITO,service.obtener(b.getId()).getEstado());
 }
 @Test void colaAntiguaEsperaAsignacionDeAgenda(){
  var fecha=LocalDateTime.of(2026,1,1,10,0);
  var a=repository.saveAndFlush(Inscripcion.builder().eventoId(1L).estudianteId(2L).fechaInscripcion(fecha).estado(EstadoInscripcion.EN_LISTA_ESPERA).build());
  var b=repository.saveAndFlush(Inscripcion.builder().eventoId(1L).estudianteId(3L).fechaInscripcion(fecha).estado(EstadoInscripcion.EN_LISTA_ESPERA).build());
  service.conciliar(1L);
  assertEquals(EstadoInscripcion.EN_LISTA_ESPERA,service.obtener(a.getId()).getEstado());
  assertEquals(2L,service.obtener(b.getId()).getPosicionEspera());
 }
 @Test void aumentarCapacidadPromueveLaCola(){
  crear(1);var b=crear(2);capacidad(2);service.conciliar(1L);
  assertEquals(EstadoInscripcion.INSCRITO,service.obtener(b.getId()).getEstado());
 }
 @Test void sinCapacidadCeroEncola(){capacidad(0);assertEquals(1L,crear(1).getPosicionEspera());}
 @Test void filtrosCombinadosYBorradoLogico(){
  var a=crear(1);crear(2);
  assertEquals(1,service.listar(1L,2L,EstadoInscripcion.EN_LISTA_ESPERA).size());
  assertTrue(service.listar(1L,1L,EstadoInscripcion.CANCELADO).isEmpty());
  service.eliminar(a.getId());assertTrue(service.listar(null,1L,null).isEmpty());
 }
 @Test void invalidoNoEntraNiEnListaDeEspera(){
  crear(1);when(usuarios.obtener(2L)).thenReturn(new UsuarioClient.Usuario(2L,"DOCENTE",true));
  assertEquals(HttpStatus.UNPROCESSABLE_ENTITY,assertThrows(ApiException.class,()->crear(2)).getStatus());
  assertEquals(1,repository.count());
 }
 @Test void dependenciaCaidaDevuelve503(){
  var ex=mock(feign.FeignException.class);when(ex.status()).thenReturn(503);when(eventos.obtener(1L)).thenThrow(ex);
  assertEquals(HttpStatus.SERVICE_UNAVAILABLE,assertThrows(ApiException.class,()->crear(1)).getStatus());
  assertEquals(0,repository.count());
 }
 @Test void referenciaInexistenteDevuelve422(){
  var ex=mock(feign.FeignException.class);when(ex.status()).thenReturn(404);when(usuarios.obtener(1L)).thenThrow(ex);
  assertEquals(HttpStatus.UNPROCESSABLE_ENTITY,assertThrows(ApiException.class,()->crear(1)).getStatus());
 }
 @Test void noCambiaIdentidadDeInscripcion(){
  var a=crear(1);assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.actualizar(a.getId(),dto(2,EstadoInscripcion.INSCRITO))).getStatus());
 }
 @Test void concurrentesNoSobrevendenNiPierdenInscripciones()throws Exception{
  capacidad(2);
  try(var executor=Executors.newFixedThreadPool(6)){
   var tasks=new ArrayList<Callable<InscripcionDto>>();
   for(long s=1;s<=8;s++){final long estudiante=s;tasks.add(()->crear(estudiante));}
   var futuros=executor.invokeAll(tasks);
   for(var f:futuros)assertNotNull(f.get(20,TimeUnit.SECONDS).getId());
  }
  assertEquals(2,service.listar(1L,null,EstadoInscripcion.INSCRITO).size());
  var cola=service.listar(1L,null,EstadoInscripcion.EN_LISTA_ESPERA);
  assertEquals(6,cola.size());
  for(int i=0;i<cola.size();i++)assertEquals((long)i+1,cola.get(i).getPosicionEspera());
 }
 @Test void filtrosHttpYEstadoInvalido()throws Exception{
  crear(1);crear(2);
  var mvc=MockMvcBuilders.webAppContextSetup(context).build();
  mvc.perform(get("/api/inscripciones").param("eventoId","1").param("estado","EN_LISTA_ESPERA"))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].estudianteId").value(2)).andExpect(jsonPath("$[0].posicionEspera").value(1));
  mvc.perform(get("/api/inscripciones").param("agendaId","10").param("page","1").param("size","1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
   .andExpect(jsonPath("$[0].posicionEspera").value(1));
  mvc.perform(get("/api/inscripciones").param("agendaId","11"))
   .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  mvc.perform(get("/api/inscripciones").param("agendaId","0"))
   .andExpect(status().isBadRequest());
  mvc.perform(get("/api/inscripciones/estudiante/1")).andExpect(status().isOk());
  mvc.perform(get("/api/inscripciones/evento/1")).andExpect(status().isOk());
  mvc.perform(get("/api/inscripciones/estado/EN_LISTA_ESPERA")).andExpect(status().isOk());
  mvc.perform(get("/api/inscripciones").param("estado","NO_EXISTE")).andExpect(status().isBadRequest());
 }
 @Test void exponeLaInscripcionConfirmadaEnElFormatoDeAsistencia() throws Exception {
  var inscrita = crear(1);
  MockMvcBuilders.webAppContextSetup(context).build()
      .perform(get("/api/inscripcion/{id}", inscrita.getId()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.idEvento").value(1))
      .andExpect(jsonPath("$.agendaId").value(10))
      .andExpect(jsonPath("$.idEstudiante").value(1))
      .andExpect(jsonPath("$.estado").value("INSCRITO"));
 }

 @Test void coordinacionDeHorarioYAdmisionCompartenElMismoCerrojo() throws Exception {
  var dentro=new CountDownLatch(1);
  var liberar=new CountDownLatch(1);
  var intentoAdmision=new CountDownLatch(1);
  var dto=new AgendaCoordinadaApi.CambioSesion(LocalDate.now().plusDays(10),LocalTime.of(10,0),LocalTime.of(11,0),"RESERVADO");
  when(cambios.reprogramar(anyString(),eq(10L),anyString(),eq(dto))).thenAnswer(i -> {
   dentro.countDown();
   if(!liberar.await(10,TimeUnit.SECONDS))throw new IllegalStateException("No se libero el cambio");
   return Map.of();
  });
  var executor=Executors.newFixedThreadPool(2);
  try {
   var cambio=executor.submit(()->coordinacion.reprogramar(10L,dto.fecha().toString(),dto));
   assertTrue(dentro.await(10,TimeUnit.SECONDS));
   var admision=executor.submit(()->{intentoAdmision.countDown();return crear(1);});
   assertTrue(intentoAdmision.await(10,TimeUnit.SECONDS));
   assertThrows(TimeoutException.class,()->admision.get(200,TimeUnit.MILLISECONDS));
   liberar.countDown();
   cambio.get(10,TimeUnit.SECONDS);
   assertNotNull(admision.get(10,TimeUnit.SECONDS).getId());
  } finally {
   liberar.countDown();
   executor.shutdownNow();
  }
 }

}


