package com.eventoitchqr.controller;

import java.net.URI;
import java.util.List;
import com.eventoitchqr.dto.*;
import com.eventoitchqr.service.QrService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/qr")
@RequiredArgsConstructor
public class QrController {
    private final QrService service;
    private final com.eventoitchqr.service.implement.LectorQr lector;

    @ModelAttribute
    public void desactivarCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
    }

    @GetMapping
    public List<CodigoQrDto> listar() { return service.listar(); }

    @GetMapping("/{id}")
    public CodigoQrDto obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @GetMapping("/eventos/{eventoId}")
    public List<CodigoQrDto> evento(@PathVariable("eventoId")Long id){return service.listar().stream().filter(q->q.getEventoId().equals(id)).toList();}
    @PostMapping("/eventos/{eventoId}/generar")
    public List<CodigoQrDto> generar(@PathVariable("eventoId")Long id){return service.generarEvento(id);}

    @PostMapping
    public ResponseEntity<CodigoQrGeneradoDto> crear(@Valid @RequestBody CodigoQrRequestDto dto) {
        CodigoQrGeneradoDto generado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/qr/" + generado.codigoQr().getId())).body(generado);
    }

    @PutMapping("/{id}")
    public CodigoQrGeneradoDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody CodigoQrRequestDto dto) {
        return service.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validar")
    public UsoQrDto validar(@Valid @RequestBody ValidarQrRequestDto dto) {
        return service.validarYUsar(dto);
    }

    @PostMapping(value="/escanear",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public UsoQrDto escanear(@RequestParam("imagen") org.springframework.web.multipart.MultipartFile imagen,
                            @RequestParam("estudianteId") Long estudianteId) {
        var dto=new ValidarQrRequestDto();
        dto.setToken(lector.leer(imagen)); dto.setEstudianteId(estudianteId);
        return service.validarYUsar(dto);
    }

    @GetMapping(value = "/{id}/imagen", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> imagen(@PathVariable("id") Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(service.obtenerImagen(id));
    }
}

