package com.eventoitch.controller;

import com.eventoitch.client.AgendaClient;
import com.eventoitch.client.AgendaCoordinadaApi;
import com.eventoitch.entity.EstadoInscripcion;
import com.eventoitch.exception.ApiException;
import com.eventoitch.repository.CupoEventoRepository;
import com.eventoitch.repository.InscripcionRepository;
import feign.FeignException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inscripciones/coordinacion")
@RequiredArgsConstructor
@Transactional(isolation=Isolation.READ_COMMITTED)
public class CoordinacionAgendaController {
    private final CupoEventoRepository cupos;
    private final InscripcionRepository inscripciones;
    private final AgendaClient agenda;
    private final AgendaCoordinadaApi cambios;

    @Value("${coordinacion.token:eventoitch-local-coordinacion}")
    private String token;

    private void bloquear() {
        cupos.asegurar(0L);
        cupos.bloquear(0L);
    }

    private <T> T ejecutar(java.util.function.Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (FeignException ex) {
            int estado=ex.status();
            if (estado==400 || estado==403 || estado==404 || estado==409 || estado==422) {
                throw new ApiException(HttpStatus.valueOf(estado), "Agenda rechazo la operacion: "+ex.contentUTF8());
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Agenda no confirmo el cambio; consulte su estado antes de reintentar");
        }
    }

    @PutMapping("/agendas/{id}")
    public Map<String,Object> actualizar(@PathVariable("id") Long id, @RequestBody Map<String,Object> dto) {
        bloquear();
        var nuevas = ejecutar(() -> cambios.preverAmpliacion(token, id, dto));
        if (nuevas == null)
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Agenda no devolvio el plan de ampliacion");
        for (var nueva : nuevas) validarCruces(id, nueva);
        return ejecutar(() -> cambios.actualizar(token,id,dto));
    }

    @DeleteMapping("/agendas/{id}")
    public void eliminar(@PathVariable("id") Long id) {
        bloquear();
        ejecutar(() -> { cambios.eliminar(token,id); return true; });
    }

    @PutMapping("/eventos/{id}/cancelar")
    public void cancelarEvento(@PathVariable("id") Long id) {
        bloquear();
        ejecutar(() -> { cambios.cancelarEvento(token,id); return true; });
    }

    @PutMapping("/agendas/{id}/sesiones/{original}")
    public Map<String,Object> reprogramar(@PathVariable("id") Long id, @PathVariable("original") String original,
            @RequestBody AgendaCoordinadaApi.CambioSesion dto) {
        bloquear();
        if (dto.fecha()==null || dto.horaInicio()==null || dto.horaFin()==null
                || !dto.horaFin().isAfter(dto.horaInicio())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Fecha y horario invalidos");
        }
        String estado=dto.estadoDisponibilidad()==null ? "RESERVADO" : dto.estadoDisponibilidad();
        if ("RESERVADO".equals(estado)) validarCruces(id,dto);
        // El mismo cerrojo utilizado al inscribirse evita una alta entre comprobar y cambiar.
        boolean sinInscripciones=!inscripciones.existsByAgendaId(id);
        return ejecutar(() -> cambios.reprogramarVerificada(token,sinInscripciones,id,original,dto));
    }

    private void validarCruces(Long agendaId, AgendaCoordinadaApi.CambioSesion dto) {
        var nueva=new AgendaClient.Sesion(dto.fecha(),dto.horaInicio(),dto.horaFin());
        var alumnos=inscripciones.filtrar(null,null,EstadoInscripcion.INSCRITO,agendaId,Pageable.unpaged());
        for (var alumno : alumnos) {
            var otras=inscripciones.filtrar(null,alumno.getEstudianteId(),EstadoInscripcion.INSCRITO,null,Pageable.unpaged());
            for (var otra : otras) {
                if (agendaId.equals(otra.getAgendaId())) continue;
                if (otra.getAgendaId()==null)
                    throw new ApiException(HttpStatus.CONFLICT,"Asigne la agenda de las inscripciones historicas antes de reprogramar");
                var sesiones=ejecutar(() -> agenda.sesiones(otra.getAgendaId()));
                if (sesiones==null)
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
        ejecutar(() -> { cambios.cancelarSesion(token,id,original); return true; });
    }
}
