
package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import itch.tpw.dto.request.TipoEspacioRequestDto;
import itch.tpw.dto.request.TipoEspacioUpdateDto;
import itch.tpw.dto.response.TipoEspacioResponseDto;
import itch.tpw.service.TipoEspacioService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tipoEspacio")
public class TipoEspacioController {

    private final TipoEspacioService tipoEspacioService;

    @PostMapping
    public ResponseEntity<TipoEspacioResponseDto> createTipoEspacio(
            @RequestBody TipoEspacioRequestDto dto) {

        TipoEspacioResponseDto guardado =
                tipoEspacioService.createTipoEspacio(dto);

        return new ResponseEntity<>(guardado, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<TipoEspacioResponseDto>>
            getAllTiposEspacio() {

        return ResponseEntity.ok(
                tipoEspacioService.getAllTiposEspacio());
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<TipoEspacioResponseDto>> getTiposByNombre(
            @RequestParam("nombre") String nombre) {

        return ResponseEntity.ok(
                tipoEspacioService.getTiposByNombre(nombre));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TipoEspacioResponseDto> getTipoEspacioById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                tipoEspacioService.getTipoEspacioById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TipoEspacioResponseDto> updateTipoEspacio(
            @PathVariable Long id,
            @RequestBody TipoEspacioUpdateDto dto) {

        return ResponseEntity.ok(
                tipoEspacioService.updateTipoEspacio(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteTipoEspacio(
            @PathVariable Long id) {

        tipoEspacioService.deleteTipoEspacio(id);

        return ResponseEntity.ok(
                "Tipo de espacio desactivado correctamente");
    }
}
