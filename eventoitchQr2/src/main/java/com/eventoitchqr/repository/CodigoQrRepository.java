package com.eventoitchqr.repository;
import java.time.LocalDate;
import java.util.*;
import com.eventoitchqr.dto.CodigoQrResumenDto;
import org.springframework.data.domain.Pageable;
import com.eventoitchqr.entity.CodigoQr;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface CodigoQrRepository extends JpaRepository<CodigoQr, Long> {
    List<CodigoQr> findAllByEliminadoFalseOrderByIdAsc();
    List<CodigoQr> findByEventoIdAndEliminadoFalseOrderByIdAsc(Long eventoId);
    List<CodigoQr> findByAgendaIdAndEliminadoFalseOrderByIdAsc(Long agendaId);

    @Query("""
     SELECT new com.eventoitchqr.dto.CodigoQrResumenDto(q.id, q.eventoId, q.agendaId,
         q.fechaEvento, q.fechaGeneracion, q.fechaExpiracion)
     FROM CodigoQr q WHERE q.eliminado=false
     AND (:eventoId IS NULL OR q.eventoId=:eventoId)
     AND (:agendaId IS NULL OR q.agendaId=:agendaId)
     AND (:fechaEvento IS NULL OR q.fechaEvento=:fechaEvento)
     ORDER BY q.id
     """)
    List<CodigoQrResumenDto> buscar(@Param("eventoId") Long eventoId, @Param("agendaId") Long agendaId,
    @Param("fechaEvento") LocalDate fechaEvento, Pageable pagina);
    Optional<CodigoQr> findByIdAndEliminadoFalse(Long id);
    Optional<CodigoQr> findByAgendaIdAndFechaEvento(Long agendaId, LocalDate fechaEvento);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("SELECT q FROM CodigoQr q WHERE q.id=:id")
    Optional<CodigoQr> bloquearPorId(@Param("id")Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("SELECT q FROM CodigoQr q WHERE q.codigoHash=:hash AND q.eliminado=false")
    Optional<CodigoQr> bloquearPorHash(@Param("hash")String hash);
}
