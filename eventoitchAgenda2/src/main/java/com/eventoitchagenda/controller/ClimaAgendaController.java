package com.eventoitchagenda.controller;

import com.eventoitchagenda.client.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.*;
import com.eventoitchagenda.service.implement.EvaluadorClimaAgenda;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agenda")
public class ClimaAgendaController {
    @org.springframework.beans.factory.annotation.Autowired
    private com.eventoitchagenda.security.AccesoRecursos accesoSeguridad;
    private final UbicacionClimaRepository ubicaciones;
    private final EvaluadorClimaAgenda evaluador;
    private final EvaluacionAgendaRepository evaluaciones;
    private final AvisoAgendaRepository avisos;
    private final EspacioClient espacios;
    private final ConsultaRemota remoto;
    public ClimaAgendaController(UbicacionClimaRepository ubicaciones,EvaluadorClimaAgenda evaluador,
            EvaluacionAgendaRepository evaluaciones,AvisoAgendaRepository avisos,EspacioClient espacios,ConsultaRemota remoto) {
        this.ubicaciones=ubicaciones;this.evaluador=evaluador;this.evaluaciones=evaluaciones;
        this.avisos=avisos;this.espacios=espacios;this.remoto=remoto;
    }
    public record Coordenadas(@NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
                              @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud) {}

    @PutMapping("/espacios/{id}/ubicacion-clima")
    public UbicacionClima configurar(@PathVariable("id") Long id,@Valid @RequestBody Coordenadas dto) {
        accesoSeguridad.validarCuerpo(dto);
        var espacio=remoto.consultar("Espacios",() -> espacios.obtener(id));
        if (!id.equals(espacio.id())) throw remoto.contrato("Espacios");
        var ubicacion=ubicaciones.findById(id).orElseGet(UbicacionClima::new);
        ubicacion.espacioId=id;ubicacion.latitud=dto.latitud();ubicacion.longitud=dto.longitud();
        return ubicaciones.saveAndFlush(ubicacion);
    }
    @PostMapping("/sesiones/{id}/evaluar-clima")
    public EvaluacionAgenda evaluar(@PathVariable("id") Long id) { return evaluador.evaluar(id,true); }

    @GetMapping("/evaluaciones-clima")
    public List<EvaluacionAgenda> evaluaciones(@RequestParam(value="page",defaultValue="0") int page) {
        if (page<0) throw new com.eventoitchagenda.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,"Pagina invalida");
        return accesoSeguridad.filtrar(evaluaciones.findAll(PageRequest.of(page,50,org.springframework.data.domain.Sort.by("id").descending())).getContent());
    }
    @GetMapping("/avisos")
    public List<AvisoAgenda> avisos(@RequestParam(value="page",defaultValue="0") int page) {
        if (page<0) throw new com.eventoitchagenda.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,"Pagina invalida");
        return accesoSeguridad.filtrar(avisos.findAll(PageRequest.of(page,50,org.springframework.data.domain.Sort.by("id").descending())).getContent());
    }
}
