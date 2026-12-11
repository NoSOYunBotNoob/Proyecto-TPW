package itch.tpw.controller;

import java.time.LocalDate;
import itch.tpw.dto.response.EventoPublicoDto;
import itch.tpw.service.CatalogoPublicoService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/publico/eventos")
public class CatalogoPublicoController {
    private final CatalogoPublicoService servicio;
    @GetMapping
    public EventoPublicoDto.Pagina listar(@RequestParam(required=false) String nombre,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="25") int size,
            @RequestParam(defaultValue="fecha_asc") String orden) {
        return servicio.listar(nombre,fechaInicio,fechaFin,page,size,orden);
    }
    @GetMapping("/{id}")
    public EventoPublicoDto obtener(@PathVariable Long id) { return servicio.obtener(id); }
}
