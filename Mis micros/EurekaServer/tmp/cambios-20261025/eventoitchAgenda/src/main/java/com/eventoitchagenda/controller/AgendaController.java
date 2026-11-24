package com.eventoitchagenda.controller;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.service.AgendaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agenda")
@RequiredArgsConstructor
public class AgendaController {
    private final AgendaService service;
    private final com.eventoitchagenda.repository.SolicitudQrRepository pendientes;
    @GetMapping("/qr/pendientes")
    public java.util.List<com.eventoitchagenda.entity.SolicitudQr> pendientes(){return pendientes.findTop10ByCompletadaFalseOrderByIdAsc();}

    @GetMapping
    public List<AgendaDto> listar(@ModelAttribute AgendaFiltroDto filtros) {
        return service.buscar(filtros);
    }

    @GetMapping("/{id}")
    public AgendaDto obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @PostMapping
    public ResponseEntity<AgendaDto> crear(@Valid @RequestBody AgendaDto dto) {
        AgendaDto resultado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/agenda/" + resultado.getId())).body(resultado);
    }

    @PutMapping("/{id}")
    public AgendaDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody AgendaDto dto) {
        return service.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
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
        @RequestParam(value="fecha",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate fecha){return service.sesionesEvento(eventoId,fecha);}
    @GetMapping("/{id}/sesiones")
    public List<SesionAgendaDto> sesiones(@PathVariable("id")Long id){return service.sesiones(id);}
    @PutMapping("/{id}/sesiones/{fechaOriginal}")
    public SesionAgendaDto mover(@PathVariable("id")Long id,
        @PathVariable("fechaOriginal") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate original,
        @Valid @RequestBody SesionAgendaRequestDto dto){return service.reprogramar(id,original,dto);}
    @DeleteMapping("/{id}/sesiones/{fechaOriginal}")
    public ResponseEntity<Void> suspender(@PathVariable("id")Long id,
        @PathVariable("fechaOriginal") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate original){
        service.cancelarSesion(id,original);return ResponseEntity.noContent().build();
    }
}

