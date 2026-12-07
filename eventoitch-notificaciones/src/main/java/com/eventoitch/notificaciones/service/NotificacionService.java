
package com.eventoitch.notificaciones.service;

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

    private final NotificacionRepository notificacionRepository;
    private final TipoNotificacionRepository tipoRepository;

    public NotificacionService(
            NotificacionRepository notificacionRepository,
            TipoNotificacionRepository tipoRepository) {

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

        var notificacion=buscarPorId(id);
        notificacion.eliminado=true;
        if ("PENDIENTE".equals(notificacion.correoEstado)) notificacion.correoEstado="CANCELADO";
        notificacionRepository.save(notificacion);
    }
}
