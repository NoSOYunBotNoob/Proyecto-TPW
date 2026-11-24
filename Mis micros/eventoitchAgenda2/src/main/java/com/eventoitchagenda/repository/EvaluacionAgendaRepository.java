package com.eventoitchagenda.repository;
import com.eventoitchagenda.entity.EvaluacionAgenda;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface EvaluacionAgendaRepository extends JpaRepository<EvaluacionAgenda,Long> {
    Optional<EvaluacionAgenda> findByClave(String clave);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EvaluacionAgenda e WHERE e.id=:id")
    Optional<EvaluacionAgenda> bloquear(@Param("id")Long id);
}
