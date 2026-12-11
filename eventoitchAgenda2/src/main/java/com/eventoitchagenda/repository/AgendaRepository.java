package com.eventoitchagenda.repository;
import java.time.LocalDate;
import java.util.*;
import com.eventoitchagenda.entity.Agenda;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AgendaRepository extends JpaRepository<Agenda, Long> {
    List<Agenda> findByPublicadaTrueAndEliminadoFalseOrderByIdAsc();
    Optional<Agenda> findByIdAndEliminadoFalse(Long id);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Agenda a WHERE a.id=:id AND a.eliminado=false")
        Optional<Agenda> bloquear(@Param("id") Long id);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Agenda a WHERE a.eventoId=:eventoId AND a.eliminado=false ORDER BY a.id")
        List<Agenda> bloquearPorEvento(@Param("eventoId") Long eventoId);
    @Query("""
 SELECT a FROM Agenda a WHERE a.eliminado=false
 AND (:eventoId IS NULL OR a.eventoId=:eventoId)
 AND (:espacioId IS NULL OR a.espacioId=:espacioId)
 AND (:todosEventos=true OR a.eventoId IN :idsEventos)
 AND (:todosEspacios=true OR a.espacioId IN :idsEspacios)
 AND (:publicada IS NULL OR a.publicada=:publicada)
 AND (:estado IS NULL OR a.estadoDisponibilidad=:estado)
 AND (:abierta IS NULL OR :abierta = CASE WHEN a.publicada=true
      AND a.estadoDisponibilidad=com.eventoitchagenda.entity.EstadoDisponibilidad.RESERVADO
      AND a.inscripcionInicio<=:ahora AND a.inscripcionFin>:ahora THEN true ELSE false END)
 AND (:conSesion=false OR EXISTS(
   SELECT s.id FROM SesionAgenda s WHERE s.agendaId=a.id AND s.eliminado=false
   AND (:estadoSesion IS NULL OR s.estadoDisponibilidad=:estadoSesion)
   AND (:desde IS NULL OR s.fecha>=:desde) AND (:hasta IS NULL OR s.fecha<=:hasta)
   AND (:hora IS NULL OR (s.horaInicio<=:hora AND s.horaFin>:hora))
   AND (:inicio IS NULL OR (s.horaInicio<:fin AND s.horaFin>:inicio))
 ))
 ORDER BY a.id
 """)
        List<Agenda> filtrar(@Param("eventoId") Long eventoId, @Param("espacioId") Long espacioId,
        @Param("todosEventos") boolean todosEventos, @Param("idsEventos") Set<Long> idsEventos,
        @Param("todosEspacios") boolean todosEspacios, @Param("idsEspacios") Set<Long> idsEspacios,
        @Param("publicada") Boolean publicada, @Param("abierta") Boolean abierta,
        @Param("ahora") java.time.LocalDateTime ahora,
        @Param("estado") com.eventoitchagenda.entity.EstadoDisponibilidad estado,
        @Param("estadoSesion") com.eventoitchagenda.entity.EstadoDisponibilidad estadoSesion,
        @Param("conSesion") boolean conSesion,
        @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
        @Param("hora") java.time.LocalTime hora,
        @Param("inicio") java.time.LocalTime inicio, @Param("fin") java.time.LocalTime fin, org.springframework.data.domain.Pageable pagina);

    @Query("""
 SELECT a FROM Agenda a WHERE a.eliminado=false
 AND (:eventoId IS NULL OR a.eventoId=:eventoId) AND (:espacioId IS NULL OR a.espacioId=:espacioId)
 AND (:fecha IS NULL OR EXISTS(SELECT s.id FROM SesionAgenda s WHERE s.agendaId=a.id AND s.eliminado=false AND s.fecha=:fecha))
 ORDER BY a.id
 """)
        List<Agenda> buscarVisibles(@Param("eventoId")Long eventoId, @Param("espacioId")Long espacioId, @Param("fecha")LocalDate fecha);
}

