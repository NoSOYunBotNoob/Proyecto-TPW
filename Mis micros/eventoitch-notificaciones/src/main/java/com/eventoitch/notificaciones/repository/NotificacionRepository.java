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
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT n FROM Notificacion n WHERE n.id=:id")
    java.util.Optional<Notificacion> bloquear(@org.springframework.data.repository.query.Param("id") Long id);
    @org.springframework.data.jpa.repository.Query("""
        SELECT n.id FROM Notificacion n
        WHERE n.eliminado=false AND n.correoEstado='PENDIENTE' AND n.correoProximoIntento<=:ahora
        ORDER BY n.id
        """)
    java.util.List<Long> pendientes(@org.springframework.data.repository.query.Param("ahora") java.time.LocalDateTime ahora,
        org.springframework.data.domain.Pageable pagina);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("""
        UPDATE Notificacion n SET n.correoEstado='INCIERTO',n.correoError='El proceso termino sin confirmar la entrega'
        WHERE n.correoEstado='ENVIANDO' AND n.correoActualizado<:limite
        """)
    int marcarInciertos(@org.springframework.data.repository.query.Param("limite") java.time.LocalDateTime limite);
}