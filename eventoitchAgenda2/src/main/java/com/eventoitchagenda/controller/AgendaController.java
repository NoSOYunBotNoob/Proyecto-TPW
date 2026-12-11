package com.eventoitchagenda.controller;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.eventoitchagenda.dto.AgendaDto;
import com.eventoitchagenda.dto.AgendaFiltroDto;
import com.eventoitchagenda.dto.DisponibilidadDto;
import com.eventoitchagenda.dto.SesionAgendaDto;
import com.eventoitchagenda.dto.SesionAgendaRequestDto;
import com.eventoitchagenda.dto.TrasladoSedeRequest;
import com.eventoitchagenda.dto.TrasladoSedeResponse;
import com.eventoitchagenda.service.AgendaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agenda")
@RequiredArgsConstructor
    public class AgendaController {
    private final AgendaService service;
    private final com.eventoitchagenda.client.CoordinacionAgendaClient coordinacion;
    private final com.eventoitchagenda.client.ConsultaRemota remoto;
    private final com.eventoitchagenda.repository.SolicitudQrRepository pendientes;
    @GetMapping("/qr/pendientes")
        public java.util.List<com.eventoitchagenda.entity.SolicitudQr> pendientes() { return service.filtrarSolicitudesQr(pendientes.findTop10ByCompletadaFalseOrderByIdAsc()); }

    @GetMapping
        public List<AgendaDto> listar(@ModelAttribute AgendaFiltroDto filtros) {
        return service.buscar(filtros);
    }

    @GetMapping("/evento/{idEvento}")
        public List<AgendaAsistencia> porEventoParaAsistencia(@PathVariable("idEvento") Long eventoId) {
        return service.listar(eventoId, null, null).stream()
            .filter(agenda -> agenda.getFechaInicioEfectiva() != null)
            .map(agenda -> new AgendaAsistencia(agenda.getId(), agenda.getEventoId(),
            agenda.getFechaInicioEfectiva().toString(), agenda.getFechaFinEfectiva().toString(),
            agenda.getEstadoDisponibilidad()))
            .toList();
    }

    public record AgendaAsistencia(Long id, Long idEvento, String fechaInicio, String fechaFin,
        com.eventoitchagenda.entity.EstadoDisponibilidad estadoDisponibilidad) {}

    @PutMapping("/evento/{idEvento}/cancelar")
        public ResponseEntity<Void> cancelarPorEvento(@PathVariable("idEvento") Long eventoId) {
        remoto.consultar("Inscripciones", () -> { coordinacion.cancelarEvento(eventoId); return true; });
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/evento/{idEvento}/sede")
        public ResponseEntity<TrasladoSedeResponse> trasladarSede(@PathVariable("idEvento") Long eventoId,
        @Valid @RequestBody TrasladoSedeRequest dto) {

        var resultado = remoto.consultar("Inscripciones", () -> coordinacion.trasladarSede(eventoId, dto));
        return "SOLICITADA".equals(resultado.confirmacionEventos())
            ? ResponseEntity.accepted().body(resultado) : ResponseEntity.ok(resultado);
    }

    @GetMapping("/{id}")
        public AgendaDto obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @PostMapping
        public ResponseEntity<AgendaDto> crear(@Valid @RequestBody AgendaDto dto) {
        service.validarSolicitudAgenda(dto, true);
        AgendaDto resultado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/agenda/" + resultado.getId())).body(resultado);
    }

    @PutMapping("/{id}")
        public AgendaDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody AgendaDto dto) {
        service.validarSolicitudAgenda(dto, false);
        return remoto.consultar("Inscripciones", () -> coordinacion.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
        public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        remoto.consultar("Inscripciones", () -> { coordinacion.eliminar(id); return true; });
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/disponibilidad")
        public DisponibilidadDto disponibilidad(@RequestParam("espacioId") Long espacioId,
        @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
        @RequestParam("horaInicio") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
        @RequestParam("horaFin") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin) {
        return service.consultarDisponibilidad(espacioId, fecha, horaInicio, horaFin);
    }

    @GetMapping("/sesiones")
        public List<SesionAgendaDto> efectivas(@RequestParam("eventoId")Long eventoId,
        @RequestParam(value="fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate fecha) { return service.sesionesEvento(eventoId, fecha); }
    @GetMapping("/{id}/sesiones/historial")
        public List<SesionAgendaDto> historial(@PathVariable("id") Long id) {
        return service.historialSesiones(id);
    }

    @GetMapping("/{id}/sesiones")
        public List<SesionAgendaDto> sesiones(@PathVariable("id")Long id) { return service.sesiones(id); }
    @PutMapping("/{id}/sesiones/{fechaOriginal}")
        public SesionAgendaDto mover(@PathVariable("id")Long id,
        @PathVariable("fechaOriginal") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate original,
        @Valid @RequestBody SesionAgendaRequestDto dto) {
        return remoto.consultar("Inscripciones", () -> coordinacion.reprogramar(id, original.toString(), dto)); }
    @DeleteMapping("/{id}/sesiones/{fechaOriginal}")
        public ResponseEntity<Void> suspender(@PathVariable("id")Long id,
        @PathVariable("fechaOriginal") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate original) {
        remoto.consultar("Inscripciones", () -> { coordinacion.cancelarSesion(id, original.toString()); return true; });
        return ResponseEntity.noContent().build();
    }
}

