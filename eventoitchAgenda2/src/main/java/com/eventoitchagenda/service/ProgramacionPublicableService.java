package com.eventoitchagenda.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.eventoitchagenda.dto.ProgramacionPublicableDto;
import com.eventoitchagenda.entity.Agenda;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
import com.eventoitchagenda.entity.SesionAgenda;
import com.eventoitchagenda.repository.AgendaRepository;
import com.eventoitchagenda.repository.SesionAgendaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProgramacionPublicableService {
    private final AgendaRepository agendas;
    private final SesionAgendaRepository sesiones;

    @Transactional(readOnly = true)
    public List<ProgramacionPublicableDto> listar(Long eventoId) {
        List<Agenda> publicadas = agendas.findByPublicadaTrueAndEliminadoFalseOrderByIdAsc().stream()
                .filter(a -> eventoId == null || eventoId.equals(a.getEventoId()))
                .filter(a -> a.getEstadoDisponibilidad() == EstadoDisponibilidad.RESERVADO
                        || a.getEstadoDisponibilidad() == EstadoDisponibilidad.POSPUESTO).toList();
        if (publicadas.isEmpty()) return List.of();
        Map<Long,List<SesionAgenda>> porAgenda = sesiones.findByAgendaIdInAndEliminadoFalseOrderByFechaOriginal(
                publicadas.stream().map(Agenda::getId).toList()).stream().collect(Collectors.groupingBy(SesionAgenda::getAgendaId));
        return publicadas.stream().map(a -> new ProgramacionPublicableDto(a.getId(),a.getEventoId(),a.getEspacioId(),
                a.getEstadoDisponibilidad().name(),a.getInscripcionInicio(),a.getInscripcionFin(),
                porAgenda.getOrDefault(a.getId(),List.of()).stream().map(s -> new ProgramacionPublicableDto.Sesion(
                        s.getId(),s.getEspacioId(),s.getFecha(),s.getHoraInicio(),s.getHoraFin(),
                        s.getEstadoDisponibilidad().name())).toList())).toList();
    }
}
