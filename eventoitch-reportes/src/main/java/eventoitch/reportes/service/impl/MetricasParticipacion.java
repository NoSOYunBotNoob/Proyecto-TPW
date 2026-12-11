package eventoitch.reportes.service.impl;

import java.time.LocalDateTime;
import java.util.*;
import eventoitch.reportes.dto.client.*;
import eventoitch.reportes.dto.response.MetricasSesionesDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Calculos tipados sobre un conjunto ya limitado al ambito y fechas del reporte. */
final class MetricasParticipacion {
    private record Clave(Long sesionId, Long personaId) {}
    private record PersonaEvento(Long eventoId, Long personaId) {}
    private record Problema(Long eventoId, Long personaId, Long espacioId) {}
    record Resultado(MetricasSesionesDto sesiones, long confirmados, long presentes, long ausentes,
        long qr, long manual, long personasUnicasPresentes) {}
    private final Map<Long, SesionAgendaClientDto> sesiones = new HashMap<>();
    private final Map<Clave, SesionAgendaClientDto> esperadas = new HashMap<>();
    private final Map<Clave, AsistenciaClientDto> registros = new HashMap<>();
    private final Set<Clave> duplicadas = new HashSet<>();
    private final List<Problema> problemas = new ArrayList<>();
    private final List<Problema> historicos = new ArrayList<>();
    private final List<InscripcionClientDto> confirmadas;
    private final LocalDateTime ahora;

    MetricasParticipacion(List<AgendaClientDto> agendas, List<InscripcionClientDto> inscripciones,
        List<AsistenciaClientDto> asistencias, LocalDateTime ahora) {
        this.ahora = ahora;
        Map<Long, AgendaClientDto> porAgenda = new HashMap<>();
        for (AgendaClientDto agenda : agendas) {
            porAgenda.put(agenda.id(), agenda);
            for (SesionAgendaClientDto sesion : agenda.sesiones()) {
                SesionAgendaClientDto anterior = sesiones.putIfAbsent(sesion.id(), sesion);
                if (anterior != null && !anterior.equals(sesion)) throw error("Sesion duplicada incompatible");
            }
        }
        confirmadas = inscripciones.stream().filter(i -> "INSCRITO".equals(i.estado())).toList();
        Map<Long, InscripcionClientDto> porInscripcion = new HashMap<>();
        for (InscripcionClientDto inscripcion : confirmadas) {
            porInscripcion.put(inscripcion.id(), inscripcion);
            AgendaClientDto agenda = porAgenda.get(inscripcion.agendaId());
            if (agenda == null) {
                problemas.add(new Problema(inscripcion.eventoId(), inscripcion.estudianteId(), null));
                continue;
            }
            for (SesionAgendaClientDto sesion : agenda.sesiones()) {
                if (!"CANCELADO".equals(sesion.estadoDisponibilidad()))
                    esperadas.put(new Clave(sesion.id(), inscripcion.estudianteId()), sesion);
            }
        }
        for (AsistenciaClientDto asistencia : asistencias) {
            if (!Integer.valueOf(1).equals(asistencia.estatus())) continue;
            InscripcionClientDto inscripcion = porInscripcion.get(asistencia.idInscripcion());
            if (inscripcion == null) {
                historicos.add(new Problema(asistencia.idEvento(), asistencia.idEstudiante(), null));
                continue;
            }
            if (!inscripcion.eventoId().equals(asistencia.idEvento()) || !inscripcion.estudianteId().equals(asistencia.idEstudiante()))
                throw error("Asistencia e inscripcion no corresponden");
            AgendaClientDto agenda = porAgenda.get(inscripcion.agendaId());
            if (agenda == null) continue;
            List<SesionAgendaClientDto> candidatas = agenda.sesiones().stream()
                .filter(s -> asistencia.sesionId() != null ? asistencia.sesionId().equals(s.id())
                : Objects.equals(asistencia.fechaAsistencia(), s.fecha()) && (asistencia.fechaHoraEntrada() == null
                || entradaValida(s, asistencia.fechaHoraEntrada()))) .toList();
            if (candidatas.size() != 1) {
                problemas.add(new Problema(asistencia.idEvento(), asistencia.idEstudiante(), agenda.espacioId()));
                continue;
            }
            SesionAgendaClientDto sesion = candidatas.getFirst();
            if ("CANCELADO".equals(sesion.estadoDisponibilidad())) continue;
            Clave clave = new Clave(sesion.id(), asistencia.idEstudiante());
            boolean manualSinHora="MANUAL".equals(asistencia.metodoValidacion()) && asistencia.sesionId() != null
                && asistencia.fechaHoraEntrada() == null && asistencia.fechaRegistro() != null
                && !asistencia.fechaRegistro().isAfter(ahora)
                && !sesion.fecha().atTime(sesion.horaInicio()).isAfter(asistencia.fechaRegistro());
            if (!Objects.equals(asistencia.fechaAsistencia(), sesion.fecha()) || asistencia.asistio() == null
                || !Set.of("QR","MANUAL").contains(asistencia.metodoValidacion() == null?"":asistencia.metodoValidacion())
                || Boolean.TRUE.equals(asistencia.asistio()) && !manualSinHora
                && (!entradaValida(sesion, asistencia.fechaHoraEntrada())
                || asistencia.fechaHoraEntrada().isAfter(ahora))) {
                problemas.add(new Problema(sesion.eventoId(), asistencia.idEstudiante(), sesion.espacioId()));
                duplicadas.add(clave);
                continue;
            }
            if (registros.putIfAbsent(clave, asistencia) != null) {
                duplicadas.add(clave);
                problemas.add(new Problema(sesion.eventoId(), asistencia.idEstudiante(), sesion.espacioId()));
            }
        }
    }

    Resultado resumir(Set<Long> eventos, Long personaId, Long espacioId) {
        List<Map.Entry<Clave, SesionAgendaClientDto>> unidades = esperadas.entrySet().stream()
            .filter(e -> eventos.contains(e.getValue().eventoId()))
            .filter(e -> personaId == null || personaId.equals(e.getKey().personaId()))
            .filter(e -> espacioId == null || espacioId.equals(e.getValue().espacioId())).toList();
        Set<PersonaEvento> conSesionRealizada = new HashSet<>(), presentes = new HashSet<>();
        Set<PersonaEvento> porRevisar = problemas.stream().filter(p -> corresponde(p, eventos, personaId, espacioId))
            .map(p -> new PersonaEvento(p.eventoId(), p.personaId())).collect(java.util.stream.Collectors.toSet());
        long realizadas = 0, asistidas = 0, ausencias = 0, qr = 0, manual = 0;
        for (Map.Entry<Clave, SesionAgendaClientDto> unidad : unidades) {
            if (!realizada(unidad.getValue())) continue;
            realizadas++;
            PersonaEvento persona = new PersonaEvento(unidad.getValue().eventoId(), unidad.getKey().personaId());
            conSesionRealizada.add(persona);
            AsistenciaClientDto registro = registros.get(unidad.getKey());
            if (duplicadas.contains(unidad.getKey())) continue;
            if (registro != null && Boolean.TRUE.equals(registro.asistio())) {
                asistidas++;
                presentes.add(persona);
                if ("QR".equals(registro.metodoValidacion())) qr++;
                if ("MANUAL".equals(registro.metodoValidacion())) manual++;
            } else if (!porRevisar.contains(persona)) ausencias++;
        }
        List<SesionAgendaClientDto> programacion = sesiones.values().stream()
            .filter(s -> eventos.contains(s.eventoId()) && !"CANCELADO".equals(s.estadoDisponibilidad()))
            .filter(s -> espacioId == null || espacioId.equals(s.espacioId()))
            .filter(s -> personaId == null || esperadas.containsKey(new Clave(s.id(), personaId))).toList();
        long terminadas = programacion.stream().filter(this::realizada).count();
        long revisar = problemas.stream().filter(p -> corresponde(p, eventos, personaId, espacioId)).count();
        long excluidos = historicos.stream().filter(p -> corresponde(p, eventos, personaId, espacioId)).count();
        long confirmados = confirmadas.stream().filter(i -> eventos.contains(i.eventoId()))
            .filter(i -> personaId == null || personaId.equals(i.estudianteId()))
            .filter(i -> espacioId == null || unidades.stream().anyMatch(u -> i.estudianteId().equals(u.getKey().personaId())
            && i.eventoId().equals(u.getValue().eventoId())))
            .map(i -> new PersonaEvento(i.eventoId(), i.estudianteId())).distinct().count();
        conSesionRealizada.removeAll(presentes);
        conSesionRealizada.removeAll(porRevisar);
        MetricasSesionesDto metricas = new MetricasSesionesDto(programacion.size(), terminadas, programacion.size()-terminadas,
            realizadas, asistidas, ausencias, unidades.size()-realizadas, revisar, excluidos,
            revisar == 0 ? porcentaje(asistidas, realizadas) : null);
        return new Resultado(metricas, confirmados, presentes.size(), conSesionRealizada.size(), qr, manual,
            presentes.stream().map(PersonaEvento::personaId).distinct().count());
    }

    boolean realizada(SesionAgendaClientDto sesion) {
        return "RESERVADO".equals(sesion.estadoDisponibilidad()) && !sesion.fecha().atTime(sesion.horaFin()).isAfter(ahora);
    }
    private boolean corresponde(Problema problema, Set<Long> eventos, Long personaId, Long espacioId) {
        return eventos.contains(problema.eventoId()) && (personaId == null || personaId.equals(problema.personaId()))
            && (espacioId == null || espacioId.equals(problema.espacioId()));
    }
    private boolean entradaValida(SesionAgendaClientDto sesion, LocalDateTime entrada) {
        return entrada != null && sesion.fecha().equals(entrada.toLocalDate())
            && !entrada.toLocalTime().isBefore(sesion.horaInicio()) && entrada.toLocalTime().isBefore(sesion.horaFin());
    }
    static Double porcentaje(long numerador, long denominador) {
        return denominador <= 0 ? null : Math.round(numerador*10000.0/denominador)/100.0;
    }
    private ResponseStatusException error(String mensaje) { return new ResponseStatusException(HttpStatus.BAD_GATEWAY, mensaje); }
}
