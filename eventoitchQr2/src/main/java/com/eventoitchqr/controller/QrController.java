package com.eventoitchqr.controller;

import java.net.URI;
import java.time.LocalDate;
import com.eventoitchqr.exception.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.List;
import com.eventoitchqr.dto.CodigoQrDto;
import com.eventoitchqr.dto.CodigoQrGeneradoDto;
import com.eventoitchqr.dto.CodigoQrRequestDto;
import com.eventoitchqr.dto.CodigoQrResumenDto;
import com.eventoitchqr.dto.UsoQrDto;
import com.eventoitchqr.dto.ValidarQrRequestDto;
import com.eventoitchqr.service.QrService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

// Identidad y alcance verificados por seguridad de usuarios.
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
    public List<CodigoQrResumenDto> listar(
    @RequestParam(required = false) Long eventoId,
    @RequestParam(required = false) Long agendaId,
    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEvento,
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size) {
        if ((page != null && page < 0) || (size != null && (size < 1 || size > 100)))
            throw new ApiException(HttpStatus.BAD_REQUEST, "page debe ser >= 0 y size entre 1 y 100");
        Pageable pagina = page == null && size == null ? Pageable.unpaged()
            : PageRequest.of(page == null ? 0 : page, size == null ? 25 : size);
        return service.filtrarResumenesQr(service.buscar(eventoId, agendaId, fechaEvento, pagina));
    }

    @GetMapping("/{id}")
    public CodigoQrDto obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @GetMapping("/eventos/{eventoId}")
    public List<CodigoQrDto> evento(@PathVariable("eventoId")Long id) { return service.filtrarCodigos(service.listarPorEvento(id)); }
    @GetMapping("/agendas/{agendaId}")
    public List<CodigoQrDto> agenda(@PathVariable("agendaId") Long id) {
        return service.filtrarCodigos(service.listarPorAgenda(id));
    }

    @PostMapping("/eventos/{eventoId}/generar")
    public List<CodigoQrDto> generar(@PathVariable("eventoId")Long id) { return service.filtrarCodigos(service.generarEvento(id)); }

    @PostMapping
    public ResponseEntity<CodigoQrGeneradoDto> crear(@Valid @RequestBody CodigoQrRequestDto dto) {
        service.validarSolicitudCodigo(dto);
        CodigoQrGeneradoDto generado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/qr/" + generado.codigoQr().getId())).body(generado);
    }

    @PutMapping("/{id}")
    public CodigoQrGeneradoDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody CodigoQrRequestDto dto) {
        service.validarSolicitudCodigo(dto);
        return service.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validar")
    public UsoQrDto validar(@Valid @RequestBody ValidarQrRequestDto dto) {
        service.validarSolicitanteQr(dto);
        return service.validarYUsar(dto);
    }

    @PostMapping(value="/escanear", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UsoQrDto escanear(@RequestParam("imagen") org.springframework.web.multipart.MultipartFile imagen,
    @RequestParam("estudianteId") Long estudianteId) {
        var dto = new ValidarQrRequestDto();
        dto.setToken(lector.leer(imagen));
        dto.setEstudianteId(estudianteId);
        return service.validarYUsar(dto);
    }

    @GetMapping(value = "/{id}/imagen", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> imagen(@PathVariable("id") Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(service.obtenerImagen(id));
    }
}



