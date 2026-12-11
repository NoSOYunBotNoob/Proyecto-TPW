package itch.tpw.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import itch.tpw.dto.ConstanciaDto;
import itch.tpw.service.ConstanciaService;
import lombok.AllArgsConstructor;

// Identidad y alcance verificados por seguridad de usuarios.
@RestController
@AllArgsConstructor
@RequestMapping("/api/constancia")
public class ConstanciaController {

    private ConstanciaService constanciaService;

    @PostMapping
    public ResponseEntity<ConstanciaDto> createConstancia(@RequestBody ConstanciaDto dto) {
        constanciaService.validarSolicitudConstancia(dto, true);
        return new ResponseEntity<>(constanciaService.createConstancia(dto), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConstanciaDto> getConstanciaById(@PathVariable("id") Long id) {
        var dto = constanciaService.getConstanciaById(id);
        return ResponseEntity.ok(dto);
    }

    @GetMapping
    public ResponseEntity<List<ConstanciaDto>> getAllConstancias() {
        return ResponseEntity.ok(constanciaService.filtrarConstancias(constanciaService.getAllConstancias()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConstanciaDto> updateConstancia(@PathVariable("id") Long id, @RequestBody ConstanciaDto dto) {
        constanciaService.validarSolicitudConstancia(dto, false);
        return ResponseEntity.ok(constanciaService.updateConstancia(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteConstancia(@PathVariable("id") Long id) {
        constanciaService.deleteConstancia(id);
        return ResponseEntity.ok("Constancia eliminado correctamente (estatus = 0) con el id " + id);
    }

    @GetMapping("/estudiante/{idEstudiante}")
    public ResponseEntity<List<ConstanciaDto>> getConstanciasByEstudiante(@PathVariable("idEstudiante") Long idEstudiante) {
        return ResponseEntity.ok(constanciaService.filtrarConstancias(constanciaService.getConstanciasByEstudiante(idEstudiante)));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getPdf(@PathVariable("id") Long id) { return ResponseEntity.ok()
            .header("Content-Disposition", "inline; filename=constancia-" + id + ".pdf")
            .body(constanciaService.generarPdf(id));
    }
}


