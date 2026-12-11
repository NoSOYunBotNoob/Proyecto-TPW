package com.eventoitch.notificaciones.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.eventoitch.notificaciones.model.Notificacion;

@Repository
public interface NotificacionRepository
        extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findByUsuarioId(Long usuarioId);

    List<Notificacion> findByLeidoFalse();

    List<Notificacion> findByUsuarioIdAndLeidoFalse(Long usuarioId);
    java.util.Optional<Notificacion> findByClaveIdempotencia(String clave);
}
