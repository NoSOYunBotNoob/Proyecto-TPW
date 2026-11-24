package com.eventoitch.notificaciones;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AvisoInscripcionRepository extends JpaRepository<AvisoInscripcion,Long> {
    @Query("SELECT a.id FROM AvisoInscripcion a WHERE a.completado=false AND a.proximoIntento<=:ahora ORDER BY a.id")
    List<Long> pendientes(@Param("ahora")LocalDateTime ahora,Pageable pagina);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AvisoInscripcion a WHERE a.id=:id")
    Optional<AvisoInscripcion> bloquear(@Param("id")Long id);
}
