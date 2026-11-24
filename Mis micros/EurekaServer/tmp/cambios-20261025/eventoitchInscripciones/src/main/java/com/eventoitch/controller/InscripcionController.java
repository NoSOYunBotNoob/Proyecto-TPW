package com.eventoitch.controller;
import java.net.URI;
import java.util.List;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.service.InscripcionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
@RestController
@RequestMapping("/api/inscripciones")
@RequiredArgsConstructor
public class InscripcionController {
    private final InscripcionService service;
    @GetMapping("/buscar")
    public InscripcionDto buscar(@RequestParam("eventoId")Long eventoId,@RequestParam("estudianteId")Long estudianteId){
        return service.buscar(eventoId,estudianteId);
    }
    @GetMapping public List<InscripcionDto> listar(
        @RequestParam(value="eventoId",required=false) Long eventoId,
        @RequestParam(value="estudianteId",required=false) Long estudianteId,
        @RequestParam(value="estado",required=false) com.eventoitch.entity.EstadoInscripcion estado) {
        return service.listar(eventoId,estudianteId,estado);
    }
    @GetMapping("/estudiante/{estudianteId}")
    public List<InscripcionDto> estudiante(@PathVariable("estudianteId") Long id) { return service.listar(null,id,null); }
    @GetMapping("/evento/{eventoId}")
    public List<InscripcionDto> evento(@PathVariable("eventoId") Long id) { return service.listar(id,null,null); }
    @GetMapping("/estado/{estado}")
    public List<InscripcionDto> estado(@PathVariable("estado") com.eventoitch.entity.EstadoInscripcion estado) { return service.listar(null,null,estado); }
    @GetMapping("/{id}") public InscripcionDto obtener(@PathVariable("id") Long id) { return service.obtener(id); }
    @PostMapping public ResponseEntity<InscripcionDto> crear(@Valid @RequestBody InscripcionDto dto) {
        var resultado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/inscripciones/" + resultado.getId())).body(resultado);
    }
    @PutMapping("/{id}") public InscripcionDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody InscripcionDto dto) { return service.actualizar(id, dto); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) { service.eliminar(id); return ResponseEntity.noContent().build(); }
}

