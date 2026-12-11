package com.eventoitch.controller;
import java.net.URI;
import java.util.List;
import com.eventoitch.exception.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.service.InscripcionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;
// Autorizacion por rol y propietario; listas filtradas antes de serializar.
@RestController
@RequestMapping("/api/inscripciones")
@RequiredArgsConstructor
public class InscripcionController {
    private final InscripcionService service;
    @GetMapping("/agendas/{agendaId}/activas")
    public boolean tieneActivas(@PathVariable("agendaId") Long agendaId) {
        return !service.listar(null, null, com.eventoitch.entity.EstadoInscripcion.INSCRITO,
            agendaId, PageRequest.of(0, 1)).isEmpty()
            || !service.listar(null, null, com.eventoitch.entity.EstadoInscripcion.EN_LISTA_ESPERA,
            agendaId, PageRequest.of(0, 1)).isEmpty();
    }

    @GetMapping("/buscar")
    public InscripcionDto buscar(@RequestParam("eventoId")Long eventoId, @RequestParam("estudianteId")Long estudianteId,
    @RequestParam(value="agendaId", required = false)Long agendaId) {
        return service.buscar(eventoId, estudianteId, agendaId);
    }
    @GetMapping public List<InscripcionDto> listar(
    @RequestParam(value="eventoId", required = false) Long eventoId,
    @RequestParam(value="estudianteId", required = false) Long estudianteId,
    @RequestParam(value="estado", required = false) com.eventoitch.entity.EstadoInscripcion estado,
    @RequestParam(required = false) Long agendaId,
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size,
    @RequestParam(value="ordenFecha", required = false) String ordenFecha) {
        if ((page != null && page < 0) || (size != null && (size < 1 || size > 100)))
            throw new ApiException(HttpStatus.BAD_REQUEST, "page debe ser >= 0 y size entre 1 y 100");
        Pageable pagina = page == null && size == null ? Pageable.unpaged()
            : PageRequest.of(page == null ? 0 : page, size == null ? 25 : size);
        if (ordenFecha != null) {
            if (!"asc".equalsIgnoreCase(ordenFecha) && !"desc".equalsIgnoreCase(ordenFecha))
                throw new ApiException(HttpStatus.BAD_REQUEST, "ordenFecha debe ser asc o desc");
            org.springframework.data.domain.Sort.Direction direccion = org.springframework.data.domain.Sort.Direction.fromString(ordenFecha);
            org.springframework.data.domain.Sort orden = org.springframework.data.domain.Sort.by(direccion, "fechaInscripcion", "id");
            pagina = pagina.isPaged() ? PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), orden)
                : Pageable.unpaged(orden);
        }
        // Aplicar el ambito propio antes de paginar, tambien para docente participante.
        if (!com.eventoitch.security.Identidad.interno() && !com.eventoitch.security.Identidad.administrador()
            && !com.eventoitch.security.Identidad.organizador()) {
            Long propio = com.eventoitch.security.Identidad.usuarioId();
            if (estudianteId != null && !propio.equals(estudianteId))
                throw new org.springframework.security.access.AccessDeniedException("Solo puede consultar sus propias inscripciones");
            estudianteId = propio;
        }
        return service.filtrarInscripciones(service.listar(eventoId, estudianteId, estado, agendaId, pagina));
    }
    @GetMapping("/estudiante/{estudianteId}")
    public List<InscripcionDto> estudiante(@PathVariable("estudianteId") Long id) { return service.filtrarInscripciones(service.listar(null, id, null)); }
    @GetMapping("/evento/{eventoId}")
    public List<InscripcionDto> evento(@PathVariable("eventoId") Long id) {  return service.filtrarInscripciones(service.listar(id, null, null)); }
    @GetMapping("/estado/{estado}")
    public List<InscripcionDto> estado(@PathVariable("estado") com.eventoitch.entity.EstadoInscripcion estado) {  return service.filtrarInscripciones(service.listar(null, null, estado)); }
    @GetMapping("/{id}") public InscripcionDto obtener(@PathVariable("id") Long id) { return service.obtener(id); }
    @PostMapping public ResponseEntity<InscripcionDto> crear(@Valid @RequestBody InscripcionDto dto) {
        service.validarSolicitudInscripcion(dto, false);
        InscripcionDto resultado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/inscripciones/" + resultado.getId())).body(resultado);
    }
    @PutMapping("/{id}") public InscripcionDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody InscripcionDto dto) {
        service.validarSolicitudInscripcion(dto, true);
        return service.actualizar(id, dto);
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) { service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}



