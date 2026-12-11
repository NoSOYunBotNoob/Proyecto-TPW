package com.eventoitch.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import com.eventoitch.client.AgendaClient;
import com.eventoitch.client.EventoApi;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.dto.SolicitudParticipacionDto;
import com.eventoitch.entity.EstadoSolicitudParticipacion;
import com.eventoitch.entity.SolicitudParticipacion;
import com.eventoitch.exception.ApiException;
import com.eventoitch.notificaciones.AvisosInscripciones;
import com.eventoitch.repository.CupoEventoRepository;
import com.eventoitch.repository.SolicitudParticipacionRepository;
import com.eventoitch.security.Identidad;
import com.eventoitch.service.implement.InscripcionServiceImp;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SolicitudParticipacionService {
    private final SolicitudParticipacionRepository solicitudes;
    private final CupoEventoRepository cupos;
    private final AgendaClient agendas;
    private final EventoApi eventos;
    private final ParticipantesService participantes;
    private final InscripcionServiceImp inscripciones;
    private final AvisosInscripciones avisos;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SolicitudParticipacionDto crear(Long agendaId) {
        positivo(agendaId);
        Long solicitanteId = Identidad.usuarioId();
        AgendaClient.Agenda agenda;
        try { agenda = agendas.obtener(agendaId); }
        catch (FeignException ex) { throw remoto(ex); }
        if (agenda == null || agenda.eventoId() == null || !agendaId.equals(agenda.id()))
            throw error(HttpStatus.BAD_GATEWAY, "Agenda incompleta");
        bloquear(agenda.eventoId());
        participantes.validarElegible(solicitanteId);
        SolicitudParticipacion existente = solicitudes.findByAgendaIdAndSolicitanteId(agendaId, solicitanteId).orElse(null);
        // Los estados terminales se conservan; repetir POST nunca reabre ni duplica.
        if (existente != null) return SolicitudParticipacionDto.desde(existente);
        inscripciones.validarAgendaSolicitud(agendaId, agenda.eventoId());
        EventoApi.AccesoEvento evento = evento(agenda.eventoId());
        if (solicitanteId.equals(evento.organizadorId())) throw new AccessDeniedException("No puede solicitar participacion en su propio evento");
        SolicitudParticipacion solicitud = new SolicitudParticipacion();
        solicitud.setSolicitanteId(solicitanteId);
        solicitud.setEventoId(agenda.eventoId());
        solicitud.setAgendaId(agendaId);
        solicitud.setEstado(EstadoSolicitudParticipacion.PENDIENTE);
        solicitud.setFechaSolicitud(ahora());
        solicitudes.saveAndFlush(solicitud);
        avisos.registrarSolicitud(solicitud, evento.organizadorId(), "Solicitud de participacion",
                "Hay una solicitud pendiente de decision para tu evento.");
        return SolicitudParticipacionDto.desde(solicitud);
    }

    public List<SolicitudParticipacionDto> propias(int page, int size) {
        return solicitudes.findBySolicitanteIdOrderByFechaSolicitudDescIdDesc(Identidad.usuarioId(), pagina(page,size))
                .stream().map(SolicitudParticipacionDto::desde).toList();
    }

    public List<SolicitudParticipacionDto> porEvento(Long eventoId, EstadoSolicitudParticipacion estado, int page, int size) {
        responsable(eventoId);
        return solicitudes.porEvento(eventoId,estado,pagina(page,size)).stream().map(SolicitudParticipacionDto::desde).toList();
    }

    public SolicitudParticipacionDto obtener(Long id) {
        SolicitudParticipacion solicitud = buscar(id);
        if (!Identidad.usuarioId().equals(solicitud.getSolicitanteId())) responsable(solicitud.getEventoId());
        return SolicitudParticipacionDto.desde(solicitud);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SolicitudParticipacionDto cancelar(Long id) {
        bloquearSolicitud(id);
        SolicitudParticipacion solicitud = buscar(id);
        if (!Identidad.usuarioId().equals(solicitud.getSolicitanteId())) throw new AccessDeniedException("Solo puede cancelar su propia solicitud");
        if (solicitud.getEstado() == EstadoSolicitudParticipacion.CANCELADA) return SolicitudParticipacionDto.desde(solicitud);
        pendiente(solicitud);
        solicitud.setEstado(EstadoSolicitudParticipacion.CANCELADA);
        solicitud.setFechaResolucion(ahora());
        solicitud.setResponsableId(Identidad.usuarioId());
        solicitud.setMotivo("Cancelada por el solicitante");
        solicitudes.saveAndFlush(solicitud);
        avisos.registrarSolicitud(solicitud, evento(solicitud.getEventoId()).organizadorId(),
                "Solicitud cancelada", "El solicitante cancelo su solicitud pendiente.");
        return SolicitudParticipacionDto.desde(solicitud);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SolicitudParticipacionDto resolver(Long id, boolean aprobar, String motivo) {
        bloquearSolicitud(id);
        SolicitudParticipacion solicitud = buscar(id);
        responsable(solicitud.getEventoId());
        if (Identidad.usuarioId().equals(solicitud.getSolicitanteId())) throw new AccessDeniedException("No puede resolver una solicitud propia");
        EstadoSolicitudParticipacion destino = aprobar ? EstadoSolicitudParticipacion.APROBADA : EstadoSolicitudParticipacion.RECHAZADA;
        if (solicitud.getEstado() == destino) return SolicitudParticipacionDto.desde(solicitud);
        pendiente(solicitud);
        if (!aprobar && (motivo == null || motivo.isBlank())) throw error(HttpStatus.BAD_REQUEST, "Indique el motivo del rechazo");
        if (motivo != null && motivo.length() > 500) throw error(HttpStatus.BAD_REQUEST, "El motivo admite hasta 500 caracteres");
        if (aprobar) participantes.validarElegible(solicitud.getSolicitanteId());
        solicitud.setEstado(destino);
        solicitud.setFechaResolucion(ahora());
        solicitud.setResponsableId(Identidad.usuarioId());
        solicitud.setMotivo(motivo == null ? null : motivo.strip());
        solicitudes.saveAndFlush(solicitud);
        if (aprobar) {
            InscripcionDto alta = new InscripcionDto();
            alta.setAgendaId(solicitud.getAgendaId());
            alta.setEventoId(solicitud.getEventoId());
            alta.setEstudianteId(solicitud.getSolicitanteId());
            InscripcionDto inscripcion = inscripciones.crear(alta);
            solicitud.setInscripcionId(inscripcion.getId());
            solicitudes.saveAndFlush(solicitud);
        }
        // Outbox local en la misma transaccion: no se publica un estado revertido.
        avisos.registrarSolicitud(solicitud, solicitud.getSolicitanteId(), aprobar ? "Participacion aprobada" : "Participacion rechazada",
                aprobar ? "Tu solicitud fue aprobada. Consulta la inscripcion para saber si tienes lugar confirmado o estas en espera."
                        : "Motivo: " + solicitud.getMotivo());
        return SolicitudParticipacionDto.desde(solicitud);
    }

    private void responsable(Long eventoId) {
        if (!(Identidad.organizador() || Identidad.administrador())
                || !Identidad.usuarioId().equals(evento(eventoId).organizadorId()))
            throw new AccessDeniedException("Solo el organizador responsable puede gestionar estas solicitudes");
    }
    private EventoApi.AccesoEvento evento(Long eventoId) {
        positivo(eventoId);
        try {
            EventoApi.AccesoEvento evento = eventos.accesoEvento(eventoId);
            if (evento == null || !eventoId.equals(evento.id()) || evento.organizadorId() == null)
                throw error(HttpStatus.BAD_GATEWAY, "Responsable de evento incompleto");
            return evento;
        } catch (FeignException ex) { throw remoto(ex); }
    }
    private void bloquearSolicitud(Long id) {
        positivo(id);
        bloquear(solicitudes.eventoDe(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Solicitud inexistente")));
    }
    private void bloquear(Long eventoId) {
        // Mismo orden que admision: cerrojo global, evento y despues agenda.
        cupos.asegurar(0L);
        cupos.asegurar(eventoId);
        cupos.bloquear(eventoId);
    }
    private SolicitudParticipacion buscar(Long id) {
        positivo(id);
        return solicitudes.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Solicitud inexistente"));
    }
    private void pendiente(SolicitudParticipacion solicitud) {
        if (solicitud.getEstado() != EstadoSolicitudParticipacion.PENDIENTE)
            throw error(HttpStatus.CONFLICT, "La solicitud ya tiene una decision terminal");
    }
    private Pageable pagina(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw error(HttpStatus.BAD_REQUEST,"page debe ser >= 0 y size entre 1 y 100");
        return PageRequest.of(page,size);
    }
    private void positivo(Long id) { if (id == null || id <= 0) throw error(HttpStatus.BAD_REQUEST,"ID debe ser positivo"); }
    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
    private ApiException remoto(FeignException ex) {
        return error(ex.status() == 404 ? HttpStatus.UNPROCESSABLE_ENTITY : HttpStatus.SERVICE_UNAVAILABLE,
                "No fue posible consultar el evento o agenda");
    }
    private ApiException error(HttpStatus status, String mensaje) { return new ApiException(status,mensaje); }
}
