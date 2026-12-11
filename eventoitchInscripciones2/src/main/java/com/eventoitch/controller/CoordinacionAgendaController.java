package com.eventoitch.controller;

import com.eventoitch.client.AgendaClient;
import com.eventoitch.client.AgendaCoordinadaApi;
import com.eventoitch.entity.EstadoInscripcion;
import com.eventoitch.exception.ApiException;
import com.eventoitch.repository.CupoEventoRepository;
import com.eventoitch.repository.InscripcionRepository;
import feign.FeignException;
import java.util.Map;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inscripciones/coordinacion")
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
    public class CoordinacionAgendaController {
    private final CupoEventoRepository cupos;
    private final InscripcionRepository inscripciones;
    private final AgendaClient agenda;
    private final AgendaCoordinadaApi cambios;

    private void bloquear() {
        cupos.asegurar(0L);
        cupos.bloquear(0L);
    }

    private <T> T ejecutar(java.util.function.Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (FeignException ex) {
            int estado = ex.status();
            if (estado == 400 || estado == 403 || estado == 404 || estado == 409 || estado == 422) {
                throw new ApiException(HttpStatus.valueOf(estado), "Agenda rechazo la operacion: "+ex.contentUTF8());
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Agenda no confirmo el cambio; consulte su estado antes de reintentar");
        }
    }

    @PutMapping("/eventos/{id}/sede")
        public Map<String, Object> trasladarSede(@PathVariable("id") Long id,
        @Valid @RequestBody AgendaCoordinadaApi.CambioSede dto) {
        if (id == null || id <= 0) throw new ApiException(HttpStatus.BAD_REQUEST,"eventoId invalido");
        bloquear();
        var confirmados = inscripciones.filtrar(id, null, EstadoInscripcion.INSCRITO, null, Pageable.unpaged());
        if (confirmados.stream().anyMatch(i -> i.getAgendaId() == null))
            throw new ApiException(HttpStatus.CONFLICT,"Asigne agenda a las inscripciones historicas antes de trasladar la sede");
        // Se conserva el criterio vigente de cupo por agenda; no se suman agendas distintas.
        long maximo = confirmados.stream().collect(java.util.stream.Collectors.groupingBy(
            com.eventoitch.entity.Inscripcion::getAgendaId, java.util.stream.Collectors.counting()))
            .values().stream().mapToLong(Long::longValue).max().orElse(0L);
        return ejecutar(() -> cambios.trasladarSede(id, dto, maximo));
    }

    @PutMapping("/agendas/{id}")
        public Map<String, Object> actualizar(@PathVariable("id") Long id, @RequestBody Map<String, Object> dto) {
        bloquear();
        var nuevas = ejecutar(() -> cambios.preverAmpliacion(id, dto));
        if (nuevas == null)
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Agenda no devolvio el plan de ampliacion");
        for (var nueva : nuevas) validarCruces(id, nueva);
        return ejecutar(() -> cambios.actualizar(id, dto));
    }

    @DeleteMapping("/agendas/{id}")
        public void eliminar(@PathVariable("id") Long id) {
        bloquear();
        ejecutar(() -> { cambios.eliminar(id); return true; });
    }

    @PutMapping("/eventos/{id}/cancelar")
        public void cancelarEvento(@PathVariable("id") Long id) {
        bloquear();
        ejecutar(() -> { cambios.cancelarEvento(id); return true; });
    }

    @PutMapping("/agendas/{id}/sesiones/{original}")
        public Map<String, Object> reprogramar(@PathVariable("id") Long id, @PathVariable("original") String original,
        @RequestBody AgendaCoordinadaApi.CambioSesion dto) {
        bloquear();
        if (dto.fecha() == null || dto.horaInicio() == null || dto.horaFin() == null
            || !dto.horaFin().isAfter(dto.horaInicio())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Fecha y horario invalidos");
        }
        String estado = dto.estadoDisponibilidad() == null ? "RESERVADO" : dto.estadoDisponibilidad();
        if ("RESERVADO".equals(estado)) validarCruces(id, dto);
        // El mismo cerrojo utilizado al inscribirse evita una alta entre comprobar y cambiar.
        boolean sinInscripciones = !inscripciones.existsByAgendaId(id);
        return ejecutar(() -> cambios.reprogramarVerificada(sinInscripciones, id, original, dto));
    }

    private void validarCruces(Long agendaId, AgendaCoordinadaApi.CambioSesion dto) {
        var nueva = new AgendaClient.Sesion(dto.fecha(), dto.horaInicio(), dto.horaFin());
        var alumnos = inscripciones.filtrar(null, null, EstadoInscripcion.INSCRITO, agendaId, Pageable.unpaged());
        for (var alumno : alumnos) {
            var otras = inscripciones.filtrar(null, alumno.getEstudianteId(), EstadoInscripcion.INSCRITO, null, Pageable.unpaged());
            for (var otra : otras) {
                if (agendaId.equals(otra.getAgendaId())) continue;
                if (otra.getAgendaId() == null)
                    throw new ApiException(HttpStatus.CONFLICT,"Asigne la agenda de las inscripciones historicas antes de reprogramar");
                var sesiones = ejecutar(() -> agenda.sesiones(otra.getAgendaId()));
                if (sesiones == null)
                    throw new ApiException(HttpStatus.BAD_GATEWAY,"Agenda devolvio sesiones incompletas");
                if (sesiones.stream().anyMatch(nueva::cruza))
                    throw new ApiException(HttpStatus.CONFLICT,
                    "El cambio cruza otra agenda del estudiante "+alumno.getEstudianteId());
            }
        }
    }

    @DeleteMapping("/agendas/{id}/sesiones/{original}")
        public void cancelarSesion(@PathVariable("id") Long id, @PathVariable("original") String original) {
        bloquear();
        ejecutar(() -> { cambios.cancelarSesion(id, original); return true; });
    }
}
