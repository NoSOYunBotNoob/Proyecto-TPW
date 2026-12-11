package com.eventoitchagenda.service;
import org.springframework.http.HttpStatus;
import java.util.HashMap;
import java.util.Map;
import com.eventoitchagenda.client.EventoApi;
import com.eventoitchagenda.dto.AgendaDto;
import com.eventoitchagenda.entity.AvisoAgenda;
import com.eventoitchagenda.entity.EvaluacionAgenda;
import com.eventoitchagenda.entity.SolicitudQr;
import com.eventoitchagenda.security.Identidad;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.eventoitchagenda.dto.AgendaFiltroDto;
import com.eventoitchagenda.dto.DisponibilidadDto;
import com.eventoitchagenda.dto.SesionAgendaDto;
import com.eventoitchagenda.dto.SesionAgendaRequestDto;
import com.eventoitchagenda.dto.TrasladoSedeRequest;
import com.eventoitchagenda.dto.TrasladoSedeResponse;

public interface AgendaService {
    List<AgendaDto> buscar(AgendaFiltroDto filtros);
    List<SesionAgendaDto> sesiones(Long agendaId);
    List<SesionAgendaDto> historialSesiones(Long agendaId);
    List<SesionAgendaDto> sesionesEvento(Long eventoId, LocalDate fecha);
    SesionAgendaDto reprogramar(Long agendaId, LocalDate fechaOriginal, SesionAgendaRequestDto dto);
    SesionAgendaDto reprogramarVerificada(Long agendaId, LocalDate fechaOriginal, SesionAgendaRequestDto dto, boolean sinInscripciones);
    void cancelarSesion(Long agendaId, LocalDate fechaOriginal);
    List<AgendaDto> listar(Long eventoId, Long espacioId, LocalDate fecha);
    AgendaDto obtener(Long id);
    AgendaDto crear(AgendaDto dto);
    AgendaDto actualizar(Long id, AgendaDto dto);
    List<SesionAgendaRequestDto> preverAmpliacion(Long id, AgendaDto dto);
    void eliminar(Long id);
    void cancelarPorEvento(Long eventoId);
    TrasladoSedeResponse trasladarSede(Long eventoId,TrasladoSedeRequest dto,long confirmados);
    DisponibilidadDto consultarDisponibilidad(Long espacioId, LocalDate fecha,
                                             LocalTime horaInicio, LocalTime horaFin);

    boolean puedeGestionarEvento(Long eventoId);
    boolean puedeGestionarAgenda(Long id);
    boolean puedeGestionarSesion(Long id);
    void validarSolicitudAgenda(AgendaDto dto, boolean alta);
    List<SolicitudQr> filtrarSolicitudesQr(List<SolicitudQr> filas);
    List<EvaluacionAgenda> filtrarEvaluacionesAgenda(List<EvaluacionAgenda> filas);
    List<AvisoAgenda> filtrarAvisosAgenda(List<AvisoAgenda> filas);
}
