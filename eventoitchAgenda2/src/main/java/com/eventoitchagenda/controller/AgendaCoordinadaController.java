package com.eventoitchagenda.controller;

import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.service.AgendaService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/interno/agenda")
@RequiredArgsConstructor
public class AgendaCoordinadaController {
    @org.springframework.beans.factory.annotation.Autowired
    private com.eventoitchagenda.security.AccesoRecursos accesoSeguridad;
    private final AgendaService service;

    @PutMapping("/evento/{id}/sede")
    public TrasladoSedeResponse trasladarSede(@PathVariable("id") Long id,
            @Valid @RequestBody TrasladoSedeRequest dto,
            @RequestHeader("X-Confirmados-Maximos") long confirmados) {
        accesoSeguridad.validarCuerpo(dto);
        return service.trasladarSede(id,dto,confirmados);
    }

    

    @PutMapping("/{id}")
    public AgendaDto actualizar(@PathVariable("id") Long id, @RequestBody AgendaDto dto) {
        accesoSeguridad.validarCuerpo(dto);
        return service.actualizar(id,dto);
    }

    @PostMapping("/{id}/prever-ampliacion")
    public java.util.List<SesionAgendaRequestDto> preverAmpliacion(@PathVariable("id") Long id, @RequestBody AgendaDto dto) {
        accesoSeguridad.validarCuerpo(dto);
        return accesoSeguridad.filtrar(service.preverAmpliacion(id, dto));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
    }

    @PutMapping("/evento/{id}/cancelar")
    public void cancelarEvento(@PathVariable("id") Long id) {
        service.cancelarPorEvento(id);
    }

    @PutMapping("/{id}/sesiones/{original}")
    public SesionAgendaDto reprogramar(@RequestHeader(value="X-Sin-Inscripciones",defaultValue="false") boolean sinInscripciones,
            @PathVariable("id") Long id, @PathVariable("original") String original,
            @RequestBody SesionAgendaRequestDto dto) {
        accesoSeguridad.validarCuerpo(dto);
        return service.reprogramarVerificada(id,LocalDate.parse(original),dto,sinInscripciones);
    }

    @DeleteMapping("/{id}/sesiones/{original}")
    public void cancelarSesion(@PathVariable("id") Long id, @PathVariable("original") String original) {
        service.cancelarSesion(id,LocalDate.parse(original));
    }
}
