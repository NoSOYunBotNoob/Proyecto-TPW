package com.eventoitchagenda.controller;

import java.util.List;
import com.eventoitchagenda.dto.ProgramacionPublicableDto;
import com.eventoitchagenda.service.ProgramacionPublicableService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/agenda/internal/programacion-publicable")
public class ProgramacionPublicableController {
    private final ProgramacionPublicableService servicio;
    @GetMapping
    public List<ProgramacionPublicableDto> listar(@RequestParam(required=false) Long eventoId) {
        return servicio.listar(eventoId);
    }
}
