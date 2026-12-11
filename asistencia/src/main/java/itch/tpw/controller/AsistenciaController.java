
package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import itch.tpw.dto.AsistenciaDto;
import itch.tpw.dto.ConteoAsistenciaDto;
import itch.tpw.dto.ResumenAsistenciaDto;
import itch.tpw.service.AsistenciaService;
import lombok.AllArgsConstructor;

// Identidad y alcance verificados por seguridad de usuarios.
@RestController
@AllArgsConstructor
@RequestMapping("/api/asistencia")
public class AsistenciaController {

    private final AsistenciaService asistenciaService;

    // Registrar asistencia manual
    @PostMapping
    public ResponseEntity<AsistenciaDto> createAsistencia(
            @RequestBody AsistenciaDto dto) {
        asistenciaService.validarSolicitudAsistencia(dto, true);
        return new ResponseEntity<>(
                asistenciaService.createAsistencia(dto),
                HttpStatus.CREATED);
    }

    // Consultar asistencia por ID
    @GetMapping("/{id}")
    public ResponseEntity<AsistenciaDto> getAsistenciaById(
            @PathVariable("id") Long id) {
        return ResponseEntity.ok(
                asistenciaService.getAsistenciaById(id));
    }

    // Consultar todas las asistencias
    @GetMapping
    public ResponseEntity<List<AsistenciaDto>> getAllAsistencias() {
        return ResponseEntity.ok(asistenciaService.filtrarAsistencias(
                asistenciaService.getAllAsistencias()));
    }

    // Actualizar asistencia
    @PutMapping("/{id}")
    public ResponseEntity<AsistenciaDto> updateAsistencia(
            @PathVariable("id") Long id,
            @RequestBody AsistenciaDto dto) {
        asistenciaService.validarSolicitudAsistencia(dto, false);
        return ResponseEntity.ok(
                asistenciaService.updateAsistencia(id, dto));
    }

    // Eliminar lógicamente una asistencia
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteAsistencia(
            @PathVariable("id") Long id) {
        asistenciaService.deleteAsistencia(id);
        return ResponseEntity.ok(
                "Asistencia eliminada correctamente (estatus = 0) con el id " + id);
    }

    // El escaneo compartido se procesa en QR: POST /api/qr/validar.

    // Consultar asistencias de un evento
    @GetMapping("/evento/{idEvento}")
    public ResponseEntity<List<AsistenciaDto>> getAsistenciasByEvento(
            @PathVariable("idEvento") Long idEvento) {
        return ResponseEntity.ok(asistenciaService.filtrarAsistencias(
                asistenciaService.getAsistenciasByEvento(idEvento)));
    }

    // Consultar conteo de asistencias de un evento
    @GetMapping("/evento/{idEvento}/conteo")
    public ResponseEntity<ConteoAsistenciaDto> getConteo(
            @PathVariable("idEvento") Long idEvento) {
        return ResponseEntity.ok(
                asistenciaService.getConteo(idEvento));
    }

    // Consultar resumen y porcentaje de asistencia
    @GetMapping("/evento/{idEvento}/estudiante/{idEstudiante}/resumen")
    public ResponseEntity<ResumenAsistenciaDto> getResumen(
            @PathVariable("idEvento") Long idEvento,
            @PathVariable("idEstudiante") Long idEstudiante) { return ResponseEntity.ok(
                asistenciaService.getResumen(idEvento, idEstudiante));
    }

    // Consultar asistencias de un estudiante en un evento
    @GetMapping("/evento/{idEvento}/estudiante/{idEstudiante}")
    public ResponseEntity<List<AsistenciaDto>> getAsistenciasByEventoYEstudiante(
            @PathVariable("idEvento") Long idEvento,
            @PathVariable("idEstudiante") Long idEstudiante) { return ResponseEntity.ok(asistenciaService.filtrarAsistencias(
                asistenciaService.getAsistenciasByEventoYEstudiante(
                        idEvento, idEstudiante)));
    }
}



