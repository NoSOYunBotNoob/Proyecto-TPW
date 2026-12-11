package com.eventoitchagenda.service.implement;

import com.eventoitchagenda.client.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.*;
import feign.FeignException;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.eventoitchagenda.exception.ApiException;

@Service
    public class EvaluadorClimaAgenda {
    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    private final SesionAgendaRepository sesiones;
    private final AgendaRepository agendas;
    private final UbicacionClimaRepository ubicaciones;
    private final EvaluacionAgendaRepository evaluaciones;
    private final ContextoEventoClient eventos;
    private final ClimaClient clima;
    private final AvisosAgenda avisos;
    @jakarta.persistence.PersistenceContext
        private EntityManager persistence;
    private final SincronizadorEstadoEvento estadosEvento;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final int horizonte;
    public EvaluadorClimaAgenda(SesionAgendaRepository sesiones, AgendaRepository agendas,
        UbicacionClimaRepository ubicaciones, EvaluacionAgendaRepository evaluaciones,
        ContextoEventoClient eventos, ClimaClient clima, AvisosAgenda avisos,
        SincronizadorEstadoEvento estadosEvento,
        PlatformTransactionManager manager,
        @Value("${app.clima.horizonte-horas:24}") int horizonte) {
        this.sesiones = sesiones;
        this.agendas = agendas;
        this.ubicaciones = ubicaciones;
        this.evaluaciones = evaluaciones;
        this.eventos = eventos;
        this.clima = clima;
        this.avisos = avisos;
        this.estadosEvento = estadosEvento;
        this.tx = new TransactionTemplate(manager);
        this.clock = Clock.system(ZONA);
        this.horizonte = Math.max(1, Math.min(360, horizonte));
    }

    public EvaluacionAgenda evaluar(Long sesionId, boolean forzar) {
        SesionAgenda sesion = sesiones.findById(sesionId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Sesion inexistente"));
        LocalDateTime ahora = ahora();
        LocalDateTime inicio = sesion.getFecha().atTime(sesion.getHoraInicio());
        LocalDateTime fin = sesion.getFecha().atTime(sesion.getHoraFin());
        Optional<Agenda> agenda = agendas.findByIdAndEliminadoFalse(sesion.getAgendaId());
        if (estadosEvento.tieneTrasladoPendiente(sesion.getEventoId()))
            throw new ApiException(HttpStatus.CONFLICT,"La sede esta pendiente de confirmacion; reintente la evaluacion despues");
        if (sesion.isEliminado() || sesion.getEstadoDisponibilidad() != EstadoDisponibilidad.RESERVADO
            || agenda.isEmpty() || agenda.get().getEstadoDisponibilidad() != EstadoDisponibilidad.RESERVADO
            || !inicio.isAfter(ahora))
            throw new ApiException(HttpStatus.CONFLICT,"Solo se evalua una sesion futura reservada");
        Optional<UbicacionClima> ubicacion = ubicaciones.findById(sesion.getEspacioId());
        String clave="sesion-"+sesionId+"-revision-"+sesion.getRevision()+"-ubicacion-"
            +ubicacion.map(u -> u.revision).orElse(-1L)+"-periodo-"+clock.instant().getEpochSecond()/600;
        EvaluacionAgenda registro = obtenerRegistro(clave, sesion);
        if (Set.of("SIN_RIESGO","POSPUESTA","OBSOLETA","OMITIDA","ALERTA").contains(registro.estado)
            || (!forzar && registro.proximoIntento.isAfter(ahora))) return registro;
        try {
            ContextoEventoClient.Evento evento = eventos.historial(sesion.getEventoId());
            if (evento == null || !sesion.getEventoId().equals(evento.id()) || evento.esAlAireLibre() == null
                || evento.estatus() == null || evento.estado() == null
                || evento.organizadorId() == null || evento.organizadorId() <= 0)
                throw new IllegalStateException("Evento incompleto");
            if (!evento.estatus() || Set.of("CANCELADO","FINALIZADO").contains(evento.estado())
                || !evento.esAlAireLibre())
                return guardar(registro.id,"OMITIDA", null, null);
            if (ubicacion.isEmpty())
                return guardar(registro.id,"FALTA_UBICACION", null,"Configure las coordenadas del espacio");
            if (inicio.isAfter(ahora.plusHours(horizonte)))
                return guardar(registro.id,"FUERA_HORIZONTE", null,"La sesion se evaluara al entrar al horizonte configurado");
            UbicacionClima lugar = ubicacion.get();
            ClimaClient.Respuesta respuesta = clima.evaluar(new ClimaClient.Solicitud(clave, sesion.getEventoId(), sesionId,
                sesion.getRevision(), inicio, fin, ZONA.getId(), lugar.latitud, lugar.longitud));
            if (respuesta == null || respuesta.id() == null || respuesta.riesgo() == null
                || !sesionId.equals(respuesta.sesionId()) || !sesion.getEventoId().equals(respuesta.eventoId())
                || !Objects.equals(sesion.getRevision(), respuesta.revision())
                || !inicio.equals(respuesta.inicio()) || !fin.equals(respuesta.fin())
                || !ZONA.getId().equals(respuesta.zonaHoraria()) || respuesta.validaHasta() == null
                || !respuesta.validaHasta().isAfter(ahora()) || respuesta.evaluadaEn() == null
                || respuesta.evaluadaEn().isAfter(ahora().plusMinutes(1)))
                throw new IllegalStateException("Evaluacion climatica incompatible o caducada");
            SesionAgenda actual = sesiones.findById(sesionId).orElseThrow();
            Optional<UbicacionClima> ubicacionActual = ubicaciones.findById(sesion.getEspacioId());
            if (!Objects.equals(actual.getRevision(), sesion.getRevision()) || ubicacionActual.isEmpty()
                || !Objects.equals(lugar.revision, ubicacionActual.get().revision))
                return guardar(registro.id,"OBSOLETA", respuesta.id(), null);
            if (!respuesta.riesgo()) return guardar(registro.id,"SIN_RIESGO", respuesta.id(), null);
            ContextoEventoClient.Evento eventoActual = eventos.historial(sesion.getEventoId());
            if (eventoActual == null || !sesion.getEventoId().equals(eventoActual.id())
                || eventoActual.organizadorId() == null || eventoActual.organizadorId() <= 0
                || eventoActual.estatus() == null || eventoActual.esAlAireLibre() == null || eventoActual.estado() == null)
                throw new IllegalStateException("Evento incompleto al confirmar el riesgo");
            if (!eventoActual.estatus() || !eventoActual.esAlAireLibre()
                || Set.of("CANCELADO","FINALIZADO").contains(eventoActual.estado()))
                return guardar(registro.id,"OMITIDA", respuesta.id(), null);
            return guardarAlerta(registro.id, sesion, lugar, eventoActual, respuesta);
        } catch (FeignException.Conflict ex) {
            return guardar(registro.id,"OBSOLETA", null,"El horario cambio durante la evaluacion");
        } catch (RuntimeException ex) {
            return guardar(registro.id,"ERROR", null, ex.getClass().getSimpleName());
        }
    }

    private EvaluacionAgenda guardarAlerta(Long registroId, SesionAgenda evaluada, UbicacionClima lugar,
        ContextoEventoClient.Evento evento, ClimaClient.Respuesta respuesta) {
        Long revisionEvaluada = evaluada.getRevision();
        Long revisionUbicacion = lugar.revision;
        Long espacioEvaluado = evaluada.getEspacioId();
        return tx.execute(status -> {
            // Misma exclusión que las decisiones de Agenda; el pronóstico se pidió fuera de esta transacción.
            Optional<Agenda> agenda = agendas.bloquear(evaluada.getAgendaId());
            SesionAgenda actual = sesiones.findById(evaluada.getId()).orElseThrow();
            Optional<UbicacionClima> ubicacionActual = ubicaciones.bloquear(evaluada.getEspacioId());
            EvaluacionAgenda registro = evaluaciones.bloquear(registroId).orElseThrow();
            // Evita validar contra entidades antiguas retenidas durante la consulta HTTP.
            persistence.refresh(actual);
            agenda.ifPresent(persistence::refresh);
            ubicacionActual.ifPresent(persistence::refresh);
            if (Set.of("ALERTA","POSPUESTA").contains(registro.estado)) return registro;
            if (agenda.isEmpty() || agenda.get().getEstadoDisponibilidad() != EstadoDisponibilidad.RESERVADO
                || actual.isEliminado() || actual.getEstadoDisponibilidad() != EstadoDisponibilidad.RESERVADO
                || !Objects.equals(actual.getRevision(), revisionEvaluada)
                || !Objects.equals(actual.getEspacioId(), espacioEvaluado)
                || ubicacionActual.isEmpty() || !Objects.equals(revisionUbicacion, ubicacionActual.get().revision)
                || !actual.getFecha().atTime(actual.getHoraInicio()).isAfter(ahora())
                || !respuesta.validaHasta().isAfter(ahora())
                || estadosEvento.tieneTrasladoPendiente(actual.getEventoId()))
                return guardar(registroId,"OBSOLETA", respuesta.id(), null);
            avisos.registrarRiesgo(actual, evento.organizadorId(), evento.titulo(), revisionUbicacion, respuesta.motivo());
            // Solo evaluación y outbox: nunca modificar la sesión ni el estado de Eventos.
            return guardar(registroId,"ALERTA", respuesta.id(), null);
        });
    }

    private EvaluacionAgenda obtenerRegistro(String clave, SesionAgenda sesion) {
        Optional<EvaluacionAgenda> existente = evaluaciones.findByClave(clave);
        if (existente.isPresent()) return existente.get();
        EvaluacionAgenda registro = new EvaluacionAgenda();
        registro.clave = clave;
        registro.sesionId = sesion.getId();
        registro.revisionSesion = sesion.getRevision();
        registro.proximoIntento = ahora();
        try { return tx.execute(status -> evaluaciones.saveAndFlush(registro)); }
        catch (org.springframework.dao.DataIntegrityViolationException ex) {
            return evaluaciones.findByClave(clave).orElseThrow(() -> ex);
        }
    }

    private EvaluacionAgenda guardar(Long id, String estado, Long consulta, String error) {
        return tx.execute(status -> {
            EvaluacionAgenda registro = evaluaciones.bloquear(id).orElseThrow();
            if (Set.of("POSPUESTA","ALERTA").contains(registro.estado)) return registro;
            registro.estado = estado;
            registro.consultaClimaId = consulta;
            registro.ultimoError = error;
            registro.intentos++;
            registro.proximoIntento = ahora().plusMinutes(Math.min(15, Math.max(1, registro.intentos)));
            return evaluaciones.saveAndFlush(registro);
        });
    }

    public void revisarProximas() {
        LocalDateTime hoy = ahora();
        for (SesionAgenda sesion : sesiones.proximas(hoy.toLocalDate(), hoy.plusHours(horizonte).toLocalDate(), org.springframework.data.domain.Pageable.unpaged())) {
            if (!sesion.getFecha().atTime(sesion.getHoraInicio()).isAfter(ahora())) continue;
            try { evaluar(sesion.getId(), false); }
            catch (RuntimeException ex) { org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo evaluar la sesion {} ({})", sesion.getId(), ex.getClass().getSimpleName()); }
        }
    }
    private LocalDateTime ahora() { return LocalDateTime.now(clock); }
}
