package com.eventoitch;

import java.time.*;
import com.eventoitchagenda.EventoitchAgendaApplication;
import com.eventoitchagenda.client.*;
import com.eventoitchagenda.dto.AgendaDto;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.exception.ApiException;
import com.eventoitchagenda.repository.AgendaRepository;
import com.eventoitchagenda.service.AgendaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EventoitchAgendaApplication.class, properties = {
    "spring.datasource.url=jdbc:h2:mem:agenda;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop", "eureka.client.enabled=false", "app.qr.automatico=false","app.clima.automatico=false","app.notificaciones.automatico=false"
})
class EventoitchAgendaApplicationTests {
    @Autowired AgendaService service;
    @Autowired AgendaRepository repository;
    @Autowired com.eventoitchagenda.repository.SesionAgendaRepository sesiones;
    @Autowired com.eventoitchagenda.repository.SolicitudQrRepository pendientes;
    @Autowired WebApplicationContext context;
    @MockitoBean com.eventoitchagenda.repository.InscripcionesAgenda inscripcionesAgenda;
 @MockitoBean CoordinacionAgendaClient coordinacion;
    @MockitoBean EventoClient eventos;
    @MockitoBean EspacioClient espacios;
    MockMvc mvc;
    final LocalDate fecha = LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(10);

    @BeforeEach void preparar() {
  when(coordinacion.actualizar(anyLong(),any())).thenAnswer(i -> service.actualizar(i.getArgument(0),i.getArgument(1)));
  doAnswer(i -> {service.eliminar(i.getArgument(0)); return null;}).when(coordinacion).eliminar(anyLong());
  when(coordinacion.reprogramar(anyLong(),anyString(),any())).thenAnswer(i ->
      service.reprogramar(i.getArgument(0),LocalDate.parse(i.getArgument(1)),i.getArgument(2)));
  doAnswer(i -> {service.cancelarSesion(i.getArgument(0),LocalDate.parse(i.getArgument(1)));return null;})
      .when(coordinacion).cancelarSesion(anyLong(),anyString());
  doAnswer(i -> {service.cancelarPorEvento(i.getArgument(0));return null;}).when(coordinacion).cancelarEvento(anyLong());
        sesiones.deleteAll(); pendientes.deleteAll(); repository.deleteAll();
        when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L, 3L, true));
        when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L, "DISPONIBLE", 1));
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    AgendaDto datos(String inicio, String fin) {
        AgendaDto dto = new AgendaDto();
        dto.setEventoId(1L); dto.setEspacioId(3L); dto.setFecha(fecha);
        dto.setHoraInicio(LocalTime.parse(inicio)); dto.setHoraFin(LocalTime.parse(fin));
        return dto;
    }
    void conflicto(AgendaDto dto) {
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> service.crear(dto)).getStatus());
    }

    @Test void creaYConsultaReserva() {
        var creada = service.crear(datos("10:00", "12:00"));
        assertNotNull(creada.getId());
        assertEquals(EstadoDisponibilidad.RESERVADO, creada.getEstadoDisponibilidad());
        assertEquals(creada.getId(), service.obtener(creada.getId()).getId());
    }

    @Test void publicarExigePeriodoYNoCambiaLaReserva() {
        var dto = datos("10:00", "12:00");
        dto.setPublicada(true);
        assertEquals(HttpStatus.BAD_REQUEST,
            assertThrows(ApiException.class, () -> service.crear(dto)).getStatus());
        dto.setInscripcionInicio(fecha.minusDays(2).atStartOfDay());
        dto.setInscripcionFin(fecha.minusDays(1).atStartOfDay());
        var creada = service.crear(dto);
        assertTrue(creada.getPublicada());
        assertEquals(dto.getInscripcionFin(), creada.getInscripcionFin());
        dto.setPublicada(false);
        var cerrada = service.actualizar(creada.getId(), dto);
        assertFalse(cerrada.getPublicada());
        assertEquals(EstadoDisponibilidad.RESERVADO, cerrada.getEstadoDisponibilidad());
    }

    @Test void impideCambiarHorarioDeAgendaConInscripciones() {
        var agenda = service.crear(datos("10:00", "12:00"));
        when(inscripcionesAgenda.tieneActivas(agenda.getId())).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
            () -> service.actualizar(agenda.getId(), datos("11:00", "13:00"))).getStatus());
        assertEquals(LocalTime.of(10, 0), service.obtener(agenda.getId()).getHoraInicio());
    }

    @Test void detectaTraslapesParcialesContenidosYDuplicados() {
        service.crear(datos("10:00", "12:00"));
        conflicto(datos("09:00", "11:00"));
        conflicto(datos("11:00", "13:00"));
        conflicto(datos("10:30", "11:00"));
        conflicto(datos("09:00", "13:00"));
        conflicto(datos("10:00", "12:00"));
        assertEquals(1, service.listar(null, null, null).size());
    }

    @Test void permiteHorariosContiguosYOtraFecha() {
        service.crear(datos("10:00", "12:00"));
        service.crear(datos("12:00", "13:00"));
        var otroDia = datos("10:00", "12:00"); otroDia.setFecha(fecha.plusDays(1));
        service.crear(otroDia);
        assertEquals(3, service.listar(1L, 3L, null).size());
        assertEquals(2, service.listar(null, null, fecha).size());
    }

    @Test void canceladoLiberaHorarioYPermaneceVisible() {
        var creada = service.crear(datos("10:00", "12:00"));
        var cancelacion = datos("10:00", "12:00");
        cancelacion.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
        service.actualizar(creada.getId(), cancelacion);
        service.crear(datos("10:00", "12:00"));
        assertEquals(2, service.listar(null, null, null).size());
    }

    @Test void cancelacionNoNecesitaServiciosRemotos() {
        var creada = service.crear(datos("10:00", "12:00"));
        clearInvocations(eventos, espacios);
        var cancelacion = datos("10:00", "12:00");
        cancelacion.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
        service.actualizar(creada.getId(), cancelacion);
        verifyNoInteractions(eventos, espacios);
    }

    @Test void bloqueadoOcupaHorario() {
        var bloqueo = datos("10:00", "12:00");
        bloqueo.setEstadoDisponibilidad(EstadoDisponibilidad.BLOQUEADO);
        service.crear(bloqueo);
        conflicto(datos("11:00", "13:00"));
    }

    @Test void borradoLogicoOcultaYLiberaHorario() {
        var creada = service.crear(datos("10:00", "12:00"));
        service.eliminar(creada.getId());
        assertTrue(service.listar(null, null, null).isEmpty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
            () -> service.obtener(creada.getId())).getStatus());
        var guardada = repository.findById(creada.getId()).orElseThrow();
        assertTrue(guardada.getEliminado()); assertNotNull(guardada.getFechaEliminacion());
        service.crear(datos("10:00", "12:00"));
    }

    @Test void actualizarExcluyePropioRegistroYRechazaOtraReserva() {
        var creada = service.crear(datos("10:00", "12:00"));
        service.actualizar(creada.getId(), datos("10:00", "12:00"));
        service.crear(datos("13:00", "14:00"));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
            () -> service.actualizar(creada.getId(), datos("11:00", "13:30"))).getStatus());
        assertEquals(LocalTime.of(12, 0), service.obtener(creada.getId()).getHoraFin());
    }

    @Test void reactivarCanceladaValidaTraslape() {
        var dto = datos("10:00", "12:00");
        dto.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
        var cancelada = service.crear(dto);
        service.crear(datos("10:00", "12:00"));
        dto.setEstadoDisponibilidad(EstadoDisponibilidad.RESERVADO);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
            () -> service.actualizar(cancelada.getId(), dto)).getStatus());
    }

    @Test void consultaDisponibilidadLibreYOcupada() {
        assertTrue(service.consultarDisponibilidad(3L, fecha, LocalTime.of(10, 0), LocalTime.of(12, 0)).disponible());
        service.crear(datos("10:00", "12:00"));
        assertFalse(service.consultarDisponibilidad(3L, fecha, LocalTime.of(11, 0), LocalTime.of(13, 0)).disponible());
    }

    @Test void espacioMantenimientoNoDisponible() {
        when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L, "MANTENIMIENTO", 1));
        conflicto(datos("10:00", "12:00"));
        assertFalse(service.consultarDisponibilidad(3L, fecha, LocalTime.of(10, 0), LocalTime.of(12, 0)).disponible());
    }

    @Test void crearUsaElEspacioDelEventoAunqueElClienteEnvieOtro() {
        var dto = datos("10:00", "12:00");
        dto.setEspacioId(4L);

        var creada = service.crear(dto);

        assertEquals(3L, creada.getEspacioId());
        verify(espacios, never()).obtener(4L);
    }

    @Test void rechazaContratoIncompleto() {
        when(espacios.obtener(3L)).thenReturn(new EspacioClient.Espacio(3L, null, 1));
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(ApiException.class,
            () -> service.crear(datos("10:00", "12:00"))).getStatus());
    }

    String json(String inicio, String fin) {
        return "{\"eventoId\":1,\"fecha\":\"" + fecha + "\","
            + "\"horaInicio\":\"" + inicio + "\",\"horaFin\":\"" + fin + "\"}";
    }

    @Test void httpCreaConLocation() throws Exception {
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON).content(json("10:00:00", "12:00:00")))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.estadoDisponibilidad").value("RESERVADO"))
            .andExpect(jsonPath("$.espacioId").value(3));
    }

    @Test void httpRechazaHorarioInvalido() throws Exception {
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON).content(json("12:00:00", "10:00:00")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.horarioValido").exists());
    }

    @Test void httpRechazaCamposAdministradosYDesconocidos() throws Exception {
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON)
            .content(json("10:00:00", "12:00:00").replace("{", "{\"id\":99,")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON)
            .content(json("10:00:00", "12:00:00").replace("{", "{\"otroCampo\":99,")))
            .andExpect(status().isBadRequest());
    }

    @Test void httpParametrosInvalidosEInexistente() throws Exception {
        mvc.perform(get("/api/agenda/999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/agenda").param("espacioId", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/agenda/disponibilidad").param("espacioId", "3"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/agenda/disponibilidad").param("espacioId", "3").param("fecha", "20-10-2026")
            .param("horaInicio", "10:00:00").param("horaFin", "12:00:00")).andExpect(status().isBadRequest());
    }

    @Test void httpServicioCaidoRetorna503SinGuardar() throws Exception {
        var fallo = mock(feign.FeignException.class); when(fallo.status()).thenReturn(503);
        when(eventos.obtener(1L)).thenThrow(fallo);
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON).content(json("10:00:00", "12:00:00")))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.mensaje").exists());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test void httpDatoRemotoInexistenteRetorna422() throws Exception {
        var fallo = mock(feign.FeignException.class); when(fallo.status()).thenReturn(404);
        when(espacios.obtener(3L)).thenThrow(fallo);
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON).content(json("10:00:00", "12:00:00")))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test void httpFechaYEstadoInvalidos() throws Exception {
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON)
            .content(json("10:00:00", "12:00:00").replace(fecha.toString(), "2026-02-30")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/agenda").contentType(MediaType.APPLICATION_JSON)
            .content(json("10:00:00", "12:00:00").replace("{", "{\"estadoDisponibilidad\":\"OTRO\",")))
            .andExpect(status().isBadRequest());
    }
}
