package com.eventoitchagenda.repository;

import com.eventoitchagenda.entity.SolicitudEstadoEvento;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface SolicitudEstadoEventoRepository extends JpaRepository<SolicitudEstadoEvento,Long> {
    List<SolicitudEstadoEvento> findTop10ByCompletadaFalseOrderByIdAsc();
    boolean existsByEventoIdAndCompletadaFalseAndIdLessThan(Long eventoId,Long id);
    boolean existsByEventoIdAndCompletadaFalse(Long eventoId);
    boolean existsByEventoIdAndCompletadaFalseAndEspacioIdIsNotNull(Long eventoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SolicitudEstadoEvento s where s.id=:id")
    Optional<SolicitudEstadoEvento> bloquear(@Param("id") Long id);
}
