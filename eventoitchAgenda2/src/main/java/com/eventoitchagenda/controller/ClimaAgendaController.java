package com.eventoitchagenda.controller;
import com.eventoitchagenda.service.AgendaService;

import com.eventoitchagenda.client.ConsultaRemota;
import com.eventoitchagenda.client.EspacioClient;
import com.eventoitchagenda.entity.AvisoAgenda;
import com.eventoitchagenda.entity.EvaluacionAgenda;
import com.eventoitchagenda.entity.UbicacionClima;
import com.eventoitchagenda.repository.AvisoAgendaRepository;
import com.eventoitchagenda.repository.EvaluacionAgendaRepository;
import com.eventoitchagenda.repository.UbicacionClimaRepository;
import com.eventoitchagenda.service.implement.EvaluadorClimaAgenda;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agenda")
public class ClimaAgendaController {
    private final AgendaService agendaAcceso;
    private final UbicacionClimaRepository ubicaciones;
    private final EvaluadorClimaAgenda evaluador;
    private final EvaluacionAgendaRepository evaluaciones;
    private final AvisoAgendaRepository avisos;
    private final EspacioClient espacios;
    private final ConsultaRemota remoto;
    public ClimaAgendaController(UbicacionClimaRepository ubicaciones, EvaluadorClimaAgenda evaluador,
        EvaluacionAgendaRepository evaluaciones, AvisoAgendaRepository avisos, EspacioClient espacios, ConsultaRemota remoto, AgendaService agendaAcceso) {
        this.agendaAcceso = agendaAcceso;
        this.ubicaciones = ubicaciones;
        this.evaluador = evaluador;
        this.evaluaciones = evaluaciones;
        this.avisos = avisos;
        this.espacios = espacios;
        this.remoto = remoto;
    }
    public record Coordenadas(@NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
    @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud) {}

    @PutMapping("/espacios/{id}/ubicacion-clima")
    public UbicacionClima configurar(@PathVariable("id") Long id, @Valid @RequestBody Coordenadas dto) {
        var espacio = remoto.consultar("Espacios", () -> espacios.obtener(id));
        if (!id.equals(espacio.id())) throw remoto.contrato("Espacios");
        var ubicacion = ubicaciones.findById(id).orElseGet(UbicacionClima::new);
        ubicacion.espacioId = id;
        ubicacion.latitud = dto.latitud();
        ubicacion.longitud = dto.longitud();
        return ubicaciones.saveAndFlush(ubicacion);
    }
    @PostMapping("/sesiones/{id}/evaluar-clima")
    public EvaluacionAgenda evaluar(@PathVariable("id") Long id) { return evaluador.evaluar(id, true); }

    @GetMapping("/evaluaciones-clima")
    public List<EvaluacionAgenda> evaluaciones(@RequestParam(value="page", defaultValue="0") int page) {
        if (page<0) throw new com.eventoitchagenda.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,"Pagina invalida");
        return agendaAcceso.filtrarEvaluacionesAgenda(evaluaciones.findAll(PageRequest.of(page, 50, org.springframework.data.domain.Sort.by("id").descending())).getContent());
    }
    @GetMapping("/avisos")
    public List<AvisoAgenda> avisos(@RequestParam(value="page", defaultValue="0") int page) {
        if (page<0) throw new com.eventoitchagenda.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,"Pagina invalida");
        return agendaAcceso.filtrarAvisosAgenda(avisos.findAll(PageRequest.of(page, 50, org.springframework.data.domain.Sort.by("id").descending())).getContent());
    }
}
