package com.eventoitchagenda;
import java.time.*;
import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.*;
import com.eventoitchagenda.client.*;
import com.eventoitchagenda.exception.ApiException;
import com.eventoitchagenda.service.implement.AgendaServiceImp;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@SpringBootTest(classes=EventoitchAgendaApplication.class,properties={
 "spring.datasource.url=jdbc:h2:mem:agenda_rangos;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop",
 "eureka.client.enabled=false","app.qr.automatico=false","app.clima.automatico=false","app.notificaciones.automatico=false"})
class AgendaRangosTest {
 @Autowired AgendaServiceImp service;@Autowired AgendaRepository agendas;@Autowired SesionAgendaRepository sesiones;
 @Autowired SolicitudQrRepository solicitudes;
 @MockitoBean com.eventoitchagenda.repository.InscripcionesAgenda inscripcionesAgenda;
 @MockitoBean EventoClient eventos;@MockitoBean EspacioClient espacios;
 final LocalDate inicio=LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(10);
 @BeforeEach void preparar(){
  sesiones.deleteAll();solicitudes.deleteAll();agendas.deleteAll();
  when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L,3L,true));
  when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L,"DISPONIBLE",1));
 }
 AgendaDto datos(LocalDate ini,LocalDate fin){
  var d=new AgendaDto();d.setEventoId(1L);d.setEspacioId(3L);d.setFechaInicio(ini);d.setFechaFin(fin);
  d.setHoraInicio(LocalTime.of(10,0));d.setHoraFin(LocalTime.of(11,0));return d;
 }
 @Test void creaRangoInclusivoDiarioYGeneracionPendiente(){
  var a=service.crear(datos(inicio,inicio.plusDays(4)));
  assertEquals(5,a.getSesiones().size());assertEquals(5,service.sesionesEvento(1L,null).size());
  assertEquals(1,solicitudes.findTop10ByCompletadaFalseOrderByIdAsc().size());
 }
 @Test void moverDiaCuatroAlSeisLiberaOriginal(){
  var a=service.crear(datos(inicio,inicio.plusDays(4)));
  var movida=service.reprogramar(a.getId(),inicio.plusDays(3),new SesionAgendaRequestDto(inicio.plusDays(5),LocalTime.of(10,0),LocalTime.of(11,0),null));
  assertEquals(inicio.plusDays(5),service.obtener(a.getId()).getFechaFinEfectiva());
  assertEquals(inicio.plusDays(5),movida.fecha());assertEquals(inicio.plusDays(3),movida.fechaOriginal());
  assertTrue(service.sesionesEvento(1L,inicio.plusDays(3)).isEmpty());
  assertEquals(1,service.sesionesEvento(1L,inicio.plusDays(5)).size());
  assertTrue(service.consultarDisponibilidad(3L,inicio.plusDays(3),LocalTime.of(10,0),LocalTime.of(11,0)).disponible());
  assertFalse(service.consultarDisponibilidad(3L,inicio.plusDays(5),LocalTime.of(10,0),LocalTime.of(11,0)).disponible());
 }
 @Test void suspensionNoBorraElHistorial(){
  var a=service.crear(datos(inicio,inicio.plusDays(4)));
  service.cancelarSesion(a.getId(),inicio.plusDays(3));
  assertEquals(4,service.sesionesEvento(1L,null).size());assertEquals(5,service.sesiones(a.getId()).size());
  assertEquals(EstadoDisponibilidad.CANCELADO,service.sesiones(a.getId()).get(3).estadoDisponibilidad());
 }
 @Test void cambiarRangoConservaExcepciones(){
  var a=service.crear(datos(inicio,inicio.plusDays(4)));
  service.reprogramar(a.getId(),inicio.plusDays(3),new SesionAgendaRequestDto(inicio.plusDays(7),LocalTime.of(10,0),LocalTime.of(11,0),null));
  service.actualizar(a.getId(),datos(inicio,inicio.plusDays(4)));
  assertTrue(service.sesionesEvento(1L,inicio.plusDays(3)).isEmpty());
  assertEquals(1,service.sesionesEvento(1L,inicio.plusDays(7)).size());
 }
 @Test void noPuedeMoverAUnHorarioOcupadoNiDuplicarOtroDiaDelMismoEvento(){
  var a=service.crear(datos(inicio,inicio.plusDays(4)));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.reprogramar(a.getId(),inicio.plusDays(3),
    new SesionAgendaRequestDto(inicio.plusDays(4),LocalTime.of(10,0),LocalTime.of(11,0),null))).getStatus());
  assertEquals(1,service.sesionesEvento(1L,inicio.plusDays(3)).size());
 }
 @Test void detectaTraslapesEnCualquierDiaDelRango(){
  service.crear(datos(inicio,inicio.plusDays(4)));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.crear(datos(inicio.plusDays(4),inicio.plusDays(8)))).getStatus());
  assertEquals(1,agendas.count());assertEquals(5,sesiones.count());
 }
 @Test void permiteRangosContiguosSinInterseccionDeDias(){
  service.crear(datos(inicio,inicio.plusDays(4)));service.crear(datos(inicio.plusDays(5),inicio.plusDays(8)));
  assertEquals(9,sesiones.count());
 }
 @Test void rechazaRangoInvertidoYDemasiadoExtenso(){
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.crear(datos(inicio.plusDays(1),inicio))).getStatus());
  assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ApiException.class,()->service.crear(datos(inicio,inicio.plusDays(366)))).getStatus());
 }
 @Test void completaSesionesFaltantesSinDuplicarlas(){
  var a=Agenda.builder().eventoId(1L).espacioId(3L).fechaInicio(inicio).fechaFin(inicio).horaInicio(LocalTime.of(10,0))
   .horaFin(LocalTime.of(11,0)).estadoDisponibilidad(EstadoDisponibilidad.RESERVADO).build();
  a=agendas.saveAndFlush(a);Long id=a.getId();
  service.migrarSesiones();service.migrarSesiones();
  assertEquals(1,sesiones.count());assertEquals(inicio,service.obtener(id).getFechaInicio());
 }
 @Test void cancelarAgendaCompletaOcultaSusSesionesEfectivas(){
  var a=service.crear(datos(inicio,inicio.plusDays(4)));
  var d=datos(inicio,inicio.plusDays(4));d.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
  service.actualizar(a.getId(),d);assertTrue(service.sesionesEvento(1L,null).isEmpty());
  assertTrue(service.consultarDisponibilidad(3L,inicio,LocalTime.of(10,0),LocalTime.of(11,0)).disponible());
 }
 @Test void cancelacionDelEventoLiberaReservasSinBorrarSesionesPasadas() {
  var hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
  var creada = service.crear(datos(hoy.minusDays(1), hoy.plusDays(1)));

  service.cancelarPorEvento(1L);
  service.cancelarPorEvento(1L);

  assertEquals(EstadoDisponibilidad.CANCELADO, service.obtener(creada.getId()).getEstadoDisponibilidad());
  assertTrue(service.sesionesEvento(1L, null).isEmpty());
  var historial = service.sesiones(creada.getId());
  assertEquals(3, historial.size());
  assertEquals(EstadoDisponibilidad.RESERVADO, historial.getFirst().estadoDisponibilidad());
  assertEquals(EstadoDisponibilidad.CANCELADO, historial.getLast().estadoDisponibilidad());
 }

 @Test void suspenderElLunesYReprogramarloNoCambiaElMartes() {
  var lunes = LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(10);
  var martes = lunes.plusDays(1);
  var agenda = service.crear(datos(lunes, martes));
  var sesionOriginal = agenda.getSesiones().getFirst();
  var sesionMartes = agenda.getSesiones().getLast();

  when(inscripcionesAgenda.tieneActivas(agenda.getId())).thenReturn(true);
  service.reprogramar(agenda.getId(), lunes, new SesionAgendaRequestDto(
      lunes,LocalTime.of(10,0),LocalTime.of(11,0),EstadoDisponibilidad.POSPUESTO));
  assertTrue(service.sesionesEvento(1L, lunes).isEmpty());
  assertEquals(sesionMartes, service.sesionesEvento(1L, martes).getFirst());

  var movida = service.reprogramar(agenda.getId(), lunes, new SesionAgendaRequestDto(
      lunes.plusWeeks(1), LocalTime.of(10, 0), LocalTime.of(11, 0), null));
  assertEquals(sesionOriginal.id(), movida.id());
  assertEquals(lunes, movida.fechaOriginal());
  assertEquals(lunes.plusWeeks(1), movida.fecha());
  assertEquals(sesionMartes, service.sesionesEvento(1L, martes).getFirst());
  assertTrue(service.sesionesEvento(1L, lunes).isEmpty());
  assertEquals(2, service.sesionesEvento(1L, null).size());
 }

 @Test void unaSesionIniciadaConservaSuFechaYEstado() {
  var ayer=LocalDate.now(ZoneId.of("America/Mexico_City")).minusDays(1);
  var creada=service.crear(datos(ayer,ayer));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.reprogramar(creada.getId(),ayer,
      new SesionAgendaRequestDto(inicio,LocalTime.of(10,0),LocalTime.of(11,0),null))).getStatus());
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.cancelarSesion(creada.getId(),ayer)).getStatus());
  assertEquals(ayer,service.historialSesiones(creada.getId()).getFirst().fecha());
 }

 @Test void eliminarAgendaConservaLasSesionesHistoricas() {
  var ayer=LocalDate.now(ZoneId.of("America/Mexico_City")).minusDays(1);
  var creada=service.crear(datos(ayer,ayer));
  service.eliminar(creada.getId());
  assertThrows(ApiException.class,()->service.obtener(creada.getId()));
  var historial=service.historialSesiones(creada.getId());
  assertEquals(1,historial.size());
  assertEquals(EstadoDisponibilidad.RESERVADO,historial.getFirst().estadoDisponibilidad());
 }

 @Test void espacioNoDisponibleEsUnaRespuestaDeNegocioValida() {
  when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L,"NO_DISPONIBLE",1));
  assertFalse(service.consultarDisponibilidad(3L,inicio,LocalTime.of(10,0),LocalTime.of(11,0)).disponible());
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.crear(datos(inicio,inicio))).getStatus());
 }

 @Test void unaSesionPospuestaSePuedeReubicarAunqueSuFechaOriginalYaPaso() {
  var ayer=LocalDate.now(ZoneId.of("America/Mexico_City")).minusDays(1);
  var dto=datos(ayer,ayer);
  dto.setEstadoDisponibilidad(EstadoDisponibilidad.POSPUESTO);
  var creada=service.crear(dto);
  var entidad=agendas.findById(creada.getId()).orElseThrow();
  entidad.setEstadoDisponibilidad(EstadoDisponibilidad.RESERVADO);
  agendas.saveAndFlush(entidad);
  var movida=service.reprogramar(creada.getId(),ayer,new SesionAgendaRequestDto(
      inicio,LocalTime.of(10,0),LocalTime.of(11,0),EstadoDisponibilidad.RESERVADO));
  assertEquals(inicio,movida.fecha());
  assertEquals(ayer,movida.fechaOriginal());
 }

}
