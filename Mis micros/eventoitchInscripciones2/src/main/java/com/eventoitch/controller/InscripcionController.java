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
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
@RestController
@RequestMapping("/api/inscripciones")
@RequiredArgsConstructor
public class InscripcionController {
    private final InscripcionService service;
    @GetMapping("/agendas/{agendaId}/activas")
    public boolean tieneActivas(@PathVariable("agendaId") Long agendaId) {
        return !service.listar(null,null,com.eventoitch.entity.EstadoInscripcion.INSCRITO,
                agendaId,PageRequest.of(0,1)).isEmpty()
            || !service.listar(null,null,com.eventoitch.entity.EstadoInscripcion.EN_LISTA_ESPERA,
                agendaId,PageRequest.of(0,1)).isEmpty();
    }

    @GetMapping("/buscar")
    public InscripcionDto buscar(@RequestParam("eventoId")Long eventoId,@RequestParam("estudianteId")Long estudianteId,
                                @RequestParam(value="agendaId",required=false)Long agendaId){
        com.eventoitch.seguridad.Acceso.propio(estudianteId); return service.buscar(eventoId,estudianteId,agendaId);
    }
    @GetMapping public List<InscripcionDto> listar(
        @RequestParam(value="eventoId",required=false) Long eventoId,
        @RequestParam(value="estudianteId",required=false) Long estudianteId,
        @RequestParam(value="estado",required=false) com.eventoitch.entity.EstadoInscripcion estado,
        @RequestParam(required=false) Long agendaId,
        @RequestParam(required=false) Integer page,
        @RequestParam(required=false) Integer size,
        @RequestParam(value="ordenFecha",required=false) String ordenFecha) {
        if ((page != null && page < 0) || (size != null && (size < 1 || size > 100)))
            throw new ApiException(HttpStatus.BAD_REQUEST, "page debe ser >= 0 y size entre 1 y 100");
        Pageable pagina = page == null && size == null ? Pageable.unpaged()
            : PageRequest.of(page == null ? 0 : page, size == null ? 25 : size);
        if (ordenFecha != null) {
            if (!"asc".equalsIgnoreCase(ordenFecha) && !"desc".equalsIgnoreCase(ordenFecha))
                throw new ApiException(HttpStatus.BAD_REQUEST, "ordenFecha debe ser asc o desc");
            var direccion = org.springframework.data.domain.Sort.Direction.fromString(ordenFecha);
            var orden = org.springframework.data.domain.Sort.by(direccion, "fechaInscripcion", "id");
            pagina = pagina.isPaged() ? PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), orden)
                : Pageable.unpaged(orden);
        }
        if(!com.eventoitch.seguridad.Acceso.personal()) estudianteId=com.eventoitch.seguridad.Acceso.usuarioId();
return service.listar(eventoId, estudianteId, estado, agendaId, pagina);
    }
    @GetMapping("/estudiante/{estudianteId}")
    public List<InscripcionDto> estudiante(@PathVariable("estudianteId") Long id) { com.eventoitch.seguridad.Acceso.propio(id); return service.listar(null,id,null); }
    @GetMapping("/evento/{eventoId}")
    public List<InscripcionDto> evento(@PathVariable("eventoId") Long id) { if(!com.eventoitch.seguridad.Acceso.personal()) return service.listar(id,com.eventoitch.seguridad.Acceso.usuarioId(),null); return service.listar(id,null,null); }
    @GetMapping("/estado/{estado}")
    public List<InscripcionDto> estado(@PathVariable("estado") com.eventoitch.entity.EstadoInscripcion estado) { if(!com.eventoitch.seguridad.Acceso.personal()) return service.listar(null,com.eventoitch.seguridad.Acceso.usuarioId(),estado); return service.listar(null,null,estado); }
    @GetMapping("/{id}") public InscripcionDto obtener(@PathVariable("id") Long id) { var resultado=service.obtener(id); com.eventoitch.seguridad.Acceso.propio(resultado.getEstudianteId()); return resultado; }
    @PostMapping public ResponseEntity<InscripcionDto> crear(@Valid @RequestBody InscripcionDto dto) {
        com.eventoitch.seguridad.Acceso.propio(dto.getEstudianteId()); var resultado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/inscripciones/" + resultado.getId())).body(resultado);
    }
    @PutMapping("/{id}") public InscripcionDto actualizar(@PathVariable("id") Long id, @Valid @RequestBody InscripcionDto dto) { return service.actualizar(id, dto); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) { com.eventoitch.seguridad.Acceso.propio(service.obtener(id).getEstudianteId()); service.eliminar(id); return ResponseEntity.noContent().build(); }
}



