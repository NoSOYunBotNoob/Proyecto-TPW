package com.eventoitch.repository;

import com.eventoitch.entity.CupoEvento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface CupoEventoRepository extends JpaRepository<CupoEvento, Long> {
    // MySQL y H2 en MODE=MySQL. El INSERT tambien serializa la primera solicitud.
    @Modifying
    @Query(value = "INSERT INTO inscripcion_cupos_evento (evento_id) VALUES (:id) ON DUPLICATE KEY UPDATE evento_id=:id", nativeQuery = true)
    void asegurar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CupoEvento c WHERE c.eventoId=:id")
    CupoEvento bloquear(@Param("id") Long id);
}
