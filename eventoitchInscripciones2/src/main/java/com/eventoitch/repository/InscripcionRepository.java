package com.eventoitch.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eventoitch.entity.EstadoInscripcion;
import com.eventoitch.entity.Inscripcion;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {
    // Incluye canceladas y eliminadas: una sesion con historial conserva su programacion.
    boolean existsByAgendaId(Long agendaId);
    @Query("""
        SELECT i FROM Inscripcion i WHERE i.eliminado=false
        AND (:eventoId IS NULL OR i.eventoId=:eventoId)
        AND (:estudianteId IS NULL OR i.estudianteId=:estudianteId)
        AND (:estado IS NULL OR i.estado=:estado)
        AND (:agendaId IS NULL OR i.agendaId=:agendaId)
        """)
    List<Inscripcion> filtrarOrdenado(@Param("eventoId") Long eventoId,
        @Param("estudianteId") Long estudianteId, @Param("estado") EstadoInscripcion estado,
        @Param("agendaId") Long agendaId, Pageable pagina);

    @Query("""
        SELECT i FROM Inscripcion i WHERE i.eliminado=false
        AND (:eventoId IS NULL OR i.eventoId=:eventoId)
        AND (:estudianteId IS NULL OR i.estudianteId=:estudianteId)
        AND (:estado IS NULL OR i.estado=:estado)
        AND (:agendaId IS NULL OR i.agendaId=:agendaId)
        ORDER BY COALESCE(i.fechaEntradaEspera,i.fechaInscripcion),i.id
        """)
    List<Inscripcion> filtrar(@Param("eventoId") Long eventoId,
        @Param("estudianteId") Long estudianteId, @Param("estado") EstadoInscripcion estado,
        @Param("agendaId") Long agendaId, Pageable pagina);

    @Query("""
        SELECT DISTINCT i.eventoId FROM Inscripcion i WHERE i.eliminado=false
        AND i.estado IN (com.eventoitch.entity.EstadoInscripcion.EN_LISTA_ESPERA, com.eventoitch.entity.EstadoInscripcion.INSCRITO)
        """)
    List<Long> eventosConEspera();

    @Query("""
        SELECT i FROM Inscripcion i WHERE i.eventoId=:eventoId AND i.eliminado=false
        AND i.estado=com.eventoitch.entity.EstadoInscripcion.EN_LISTA_ESPERA
        ORDER BY COALESCE(i.fechaEntradaEspera,i.fechaInscripcion),i.id
        """)
    List<Inscripcion> cola(@Param("eventoId") Long eventoId);

    @Query("SELECT i.eventoId FROM Inscripcion i WHERE i.id=:id AND i.eliminado=false")
    Optional<Long> eventoDe(@Param("id") Long id);

    List<Inscripcion> findByEventoIdAndEstadoAndEliminadoFalseOrderByFechaInscripcionAscIdAsc(Long eventoId, EstadoInscripcion estado);

    List<Inscripcion> findByEventoIdAndAgendaIdAndEstadoAndEliminadoFalseOrderByFechaInscripcionAscIdAsc(
        Long eventoId, Long agendaId, EstadoInscripcion estado);

    long countByEventoIdAndAgendaIdAndEstadoAndEliminadoFalse(Long eventoId, Long agendaId, EstadoInscripcion estado);

    long countByEventoIdAndEstadoAndEliminadoFalse(Long eventoId, EstadoInscripcion estado);

    @Override
    @Query("SELECT i FROM Inscripcion i WHERE i.eliminado = false")
    List<Inscripcion> findAll();

    @Override
    @Query("SELECT i FROM Inscripcion i WHERE i.id = :id AND i.eliminado = false")
    Optional<Inscripcion> findById(@Param("id") Long id);

    @Override
    @Query("""
            SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END
            FROM Inscripcion i
            WHERE i.id = :id
              AND i.eliminado = false
            """)
    boolean existsById(@Param("id") Long id);

    List<Inscripcion> findAllByEliminadoFalse();

    Optional<Inscripcion> findByIdAndEliminadoFalse(Long id);

    List<Inscripcion> findAllByEventoIdAndEliminadoFalse(Long eventoId);

    List<Inscripcion> findAllByEstudianteIdAndEliminadoFalse(Long estudianteId);

    List<Inscripcion> findAllByEstadoAndEliminadoFalse(EstadoInscripcion estado);

    /*
     * Uso administrativo: incluye registros eliminados para poder restaurarlos
     * y reutilizar la misma fila protegida por la restriccion UNIQUE.
     */
    @Query("""
            SELECT i
            FROM Inscripcion i
            WHERE i.agendaId = :agendaId
              AND i.estudianteId = :estudianteId
            """)
    Optional<Inscripcion> findIncludingEliminadosByAgendaIdAndEstudianteId(
            @Param("agendaId") Long agendaId,
            @Param("estudianteId") Long estudianteId
    );

    @Query("SELECT i FROM Inscripcion i WHERE i.id=:id")
    Optional<Inscripcion> historica(@Param("id") Long id);
}

