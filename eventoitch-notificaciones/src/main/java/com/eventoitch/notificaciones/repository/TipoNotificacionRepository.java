package com.eventoitch.notificaciones.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.eventoitch.notificaciones.model.TipoNotificacion;

@Repository
public interface TipoNotificacionRepository
        extends JpaRepository<TipoNotificacion, Long> {

    Optional<TipoNotificacion> findByNombre(String nombre);

    // Conserva los tipos existentes y sus referencias al repetir el arranque en MySQL.
    @Modifying
    @Query(value="""
        INSERT INTO tipos_notificacion (nombre,descripcion)
        VALUES (:nombre,:descripcion)
        ON DUPLICATE KEY UPDATE nombre=:nombre
        """, nativeQuery=true)
    int insertarSiAusente(@Param("nombre") String nombre,
                         @Param("descripcion") String descripcion);

}
