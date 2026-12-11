package com.eventoitchagenda.repository;
import java.time.*;
import java.util.*;
import com.eventoitchagenda.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SesionAgendaRepository extends JpaRepository<SesionAgenda, Long> {
    List<SesionAgenda> findByAgendaIdOrderByFechaOriginal(Long agendaId);
    List<SesionAgenda> findByAgendaIdInAndEliminadoFalseOrderByFechaOriginal(List<Long> agendaIds);
    @Query("SELECT s FROM SesionAgenda s, Agenda a WHERE a.id=s.agendaId AND a.eliminado=false AND a.estadoDisponibilidad=com.eventoitchagenda.entity.EstadoDisponibilidad.RESERVADO AND s.eliminado=false AND s.estadoDisponibilidad=com.eventoitchagenda.entity.EstadoDisponibilidad.RESERVADO AND s.eventoId=:eventoId ORDER BY s.fecha,s.horaInicio")
    List<SesionAgenda> reservadas(@Param("eventoId")Long eventoId);
    @Query("""
 SELECT COUNT(s) FROM SesionAgenda s WHERE s.eliminado=false AND s.espacioId=:espacioId AND s.fecha=:fecha
 AND EXISTS(SELECT a.id FROM Agenda a WHERE a.id=s.agendaId AND a.eliminado=false AND a.estadoDisponibilidad IN :estados) AND s.estadoDisponibilidad IN :estados AND s.horaInicio<:fin AND s.horaFin>:inicio AND (:excluirId IS NULL OR s.id<>:excluirId)
 """)
    long contarTraslapes(@Param("espacioId")Long espacioId, @Param("fecha")LocalDate fecha, @Param("inicio")LocalTime inicio,
    @Param("fin")LocalTime fin, @Param("excluirId")Long excluirId, @Param("estados")List<EstadoDisponibilidad> estados);
    @Query("""
  SELECT s FROM SesionAgenda s, Agenda a WHERE a.id=s.agendaId AND a.eliminado=false
  AND a.estadoDisponibilidad=com.eventoitchagenda.entity.EstadoDisponibilidad.RESERVADO
  AND s.eliminado=false AND s.estadoDisponibilidad=com.eventoitchagenda.entity.EstadoDisponibilidad.RESERVADO
  AND s.fecha>=:desde AND s.fecha<=:hasta ORDER BY s.fecha,s.horaInicio,s.id
  """)
    List<SesionAgenda> proximas(@Param("desde")LocalDate desde, @Param("hasta")LocalDate hasta, org.springframework.data.domain.Pageable pagina);
}
