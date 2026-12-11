
package com.eventoitch.notificaciones.service;
import com.eventoitch.notificaciones.client.InscripcionClient;
import com.eventoitch.notificaciones.client.EventoClient;
import com.eventoitch.notificaciones.security.Identidad;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventoitch.notificaciones.dto.NotificacionRequest;
import com.eventoitch.notificaciones.model.Notificacion;
import com.eventoitch.notificaciones.model.TipoNotificacion;
import com.eventoitch.notificaciones.repository.NotificacionRepository;
import com.eventoitch.notificaciones.repository.TipoNotificacionRepository;

@Service
public class NotificacionService {
    private final InscripcionClient inscripcionesAcceso;
    private final EventoClient eventosAcceso;

    private final NotificacionRepository notificacionRepository;
    private final TipoNotificacionRepository tipoRepository;

    public NotificacionService(
            NotificacionRepository notificacionRepository,
            TipoNotificacionRepository tipoRepository,
            EventoClient eventosAcceso,
            InscripcionClient inscripcionesAcceso) {
        this.eventosAcceso = eventosAcceso;
        this.inscripcionesAcceso = inscripcionesAcceso;

        this.notificacionRepository = notificacionRepository;
        this.tipoRepository = tipoRepository;
    }

    @Transactional
    public Notificacion crear(NotificacionRequest request) {

        TipoNotificacion tipo = tipoRepository
                .findById(request.getTipoNotificacionId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el tipo de notificación indicado"));

        Notificacion notificacion = new Notificacion();

        notificacion.setUsuarioId(request.getUsuarioId());
        notificacion.eventoId = request.getEventoId();
        notificacion.setTitulo(request.getTitulo());
        notificacion.setMensaje(request.getMensaje());
        notificacion.setTipoNotificacion(tipo);
        notificacion.setLeido(false);

        return notificacionRepository.save(notificacion);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> obtenerTodas() {
        return notificacionRepository.findAll().stream().filter(n -> !n.eliminado).toList();
    }

    @Transactional(readOnly = true)
    public List<Notificacion> obtenerPorUsuario(Long usuarioId) {
        return notificacionRepository.findByUsuarioId(usuarioId).stream().filter(n -> !n.eliminado).toList();
    }

    @Transactional(readOnly = true)
    public List<Notificacion> obtenerNoLeidas() {
        return notificacionRepository.findByLeidoFalse().stream().filter(n -> !n.eliminado).toList();
    }

    @Transactional(readOnly = true)
    public List<Notificacion> obtenerNoLeidasPorUsuario(Long usuarioId) {
        return notificacionRepository.findByUsuarioIdAndLeidoFalse(usuarioId).stream().filter(n -> !n.eliminado).toList();
    }

    @Transactional
    public Notificacion marcarComoLeida(Long id) {

        Notificacion notificacion = buscarPorId(id);
        notificacion.setLeido(true);

        return notificacionRepository.save(notificacion);
    }

    @Transactional
    public Notificacion buscarPorId(Long id) {

        return notificacionRepository.findById(id).filter(n -> !n.eliminado)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe una notificación con ID: " + id));
    }

    @Transactional
    public void eliminar(Long id) {

        Notificacion notificacion=buscarPorId(id);
        notificacion.eliminado=true;
        notificacionRepository.save(notificacion);
    }


    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            EventoClient.AccesoEvento evento = eventosAcceso.accesoEvento(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeAccederNotificacion(Long id) {
        if (Identidad.administrador()) { return true; }
        return id != null && notificacionRepository.findById(id)
                .map(fila -> Identidad.usuarioId().equals(fila.getUsuarioId())).orElse(false);
    }

    public boolean puedeConsultarNotificacionesUsuario(Long usuarioId) {
        return Identidad.administrador() || Identidad.usuarioId().equals(usuarioId);
    }

    public boolean puedeEnviarNotificacion(Long id) {
        if (Identidad.administrador()) { return true; }
        return id != null && notificacionRepository.findById(id)
                .map(fila -> puedeGestionarEvento(fila.eventoId)).orElse(false);
    }

    public void validarDestinatarioNotificacion(NotificacionRequest solicitud) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if (solicitud.getEventoId() == null || solicitud.getUsuarioId() == null
                || !puedeGestionarEvento(solicitud.getEventoId())) {
            throw new org.springframework.security.access.AccessDeniedException("Destinatario fuera del evento a cargo");
        }
        try {
            List<InscripcionClient.Participacion> filas =
                    inscripcionesAcceso.listarParticipacion(solicitud.getEventoId(), solicitud.getUsuarioId());
            if (filas == null || filas.stream().noneMatch(fila -> "INSCRITO".equals(fila.estado()))) {
                throw new org.springframework.security.access.AccessDeniedException("El destinatario debe estar inscrito");
            }
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible comprobar la inscripcion del destinatario");
        }
    }

    public List<Notificacion> filtrarNotificaciones(List<Notificacion> filas) {
        if (Identidad.interno() || Identidad.administrador()) { return filas; }
        return filas.stream().filter(fila -> Identidad.usuarioId().equals(fila.getUsuarioId())).toList();
    }

    public List<TipoNotificacion> filtrarTiposNotificacion(List<TipoNotificacion> filas) {
        // Conserva el resultado del filtro anterior: catalogo visible solo para admin/interno.
        return Identidad.interno() || Identidad.administrador() ? filas : List.of();
    }

}
