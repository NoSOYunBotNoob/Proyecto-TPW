package com.eventoitchagenda.repository;
import com.eventoitchagenda.entity.AvisoAgenda;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AvisoAgendaRepository extends JpaRepository<AvisoAgenda,Long> {
    boolean existsByClave(String clave);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AvisoAgenda a WHERE a.id=:id")
    Optional<AvisoAgenda> bloquear(@Param("id") Long id);
    @Query("SELECT a.id FROM AvisoAgenda a WHERE a.completado=false AND a.proximoIntento<=:ahora ORDER BY a.id")
    List<Long> pendientes(@Param("ahora")LocalDateTime ahora,Pageable pagina);
}
