package com.eventoitchagenda.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.eventoitchagenda.dto.*;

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
}

