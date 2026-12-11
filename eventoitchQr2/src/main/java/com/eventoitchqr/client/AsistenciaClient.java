package com.eventoitchqr.client;

import feign.FeignException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AsistenciaClient {
    private final AsistenciaApi api;

    public AsistenciaClient(AsistenciaApi api) {
        this.api = api;
    }

    public Respuesta registrar(Solicitud solicitud) {
        var alta = new AsistenciaApi.Alta(solicitud.inscripcionId(), solicitud.eventoId(),
            solicitud.estudianteId(), solicitud.fechaEvento(), solicitud.fechaHoraEntrada(),
            solicitud.metodoValidacion(), true, solicitud.sesionId());
        try {
            return adaptar(api.registrar(alta), true);
        } catch (FeignException.Conflict conflicto) {
            List<AsistenciaApi.Registro> registros = api.consultar(solicitud.eventoId(), solicitud.estudianteId());
            if (registros == null) {
                return null;
            }
            var coincidencias = registros.stream().filter(registro -> corresponde(registro, solicitud)).toList();
            if (coincidencias.size() != 1) {
                throw conflicto;
            }
            return adaptar(coincidencias.getFirst(), false);
        }
    }

    private static boolean corresponde(AsistenciaApi.Registro registro, Solicitud solicitud) {
        return registro != null && registro.id() != null
            && (registro.fechaHoraEntrada() != null || "MANUAL".equals(registro.metodoValidacion()))
            && solicitud.inscripcionId().equals(registro.idInscripcion())
            && solicitud.eventoId().equals(registro.idEvento())
            && solicitud.estudianteId().equals(registro.idEstudiante())
            && solicitud.fechaEvento().equals(registro.fechaAsistencia())
            && solicitud.sesionId().equals(registro.sesionId())
            && Boolean.TRUE.equals(registro.asistio());
    }

    private static Respuesta adaptar(AsistenciaApi.Registro registro, boolean registradaAhora) {
        if (registro == null) {
            return null;
        }
        return new Respuesta(registro.id(), registro.idInscripcion(), registro.idEvento(),
            registro.idEstudiante(), registro.fechaAsistencia(), registro.fechaHoraEntrada(),
            registro.metodoValidacion(), registro.asistio(),
            registro.registradaAhora()==null ? registradaAhora : registro.registradaAhora(),registro.sesionId());
    }

    public record Solicitud(Long inscripcionId, Long eventoId, Long estudianteId,
                            LocalDate fechaEvento, String metodoValidacion, LocalDateTime fechaHoraEntrada,Long sesionId) {
        public Solicitud(Long inscripcionId,Long eventoId,Long estudianteId,LocalDate fechaEvento,
                String metodoValidacion,LocalDateTime fechaHoraEntrada) {
            this(inscripcionId,eventoId,estudianteId,fechaEvento,metodoValidacion,fechaHoraEntrada,null);
        }
    }

    public record Respuesta(Long id, Long inscripcionId, Long eventoId, Long estudianteId,
                            LocalDate fechaEvento, LocalDateTime fechaHoraEntrada,
                            String metodoValidacion, Boolean asistio, Boolean registradaAhora,Long sesionId) {
        public Respuesta(Long id,Long inscripcionId,Long eventoId,Long estudianteId,LocalDate fechaEvento,
                LocalDateTime fechaHoraEntrada,String metodoValidacion,Boolean asistio,Boolean registradaAhora) {
            this(id,inscripcionId,eventoId,estudianteId,fechaEvento,fechaHoraEntrada,metodoValidacion,asistio,registradaAhora,null);
        }
    }
}
