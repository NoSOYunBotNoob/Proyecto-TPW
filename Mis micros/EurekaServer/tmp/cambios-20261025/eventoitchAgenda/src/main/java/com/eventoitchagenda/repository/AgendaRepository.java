package com.eventoitchagenda.repository;
import java.time.LocalDate;
import java.util.*;
import com.eventoitchagenda.entity.Agenda;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AgendaRepository extends JpaRepository<Agenda,Long>{
 Optional<Agenda> findByIdAndEliminadoFalse(Long id);
 @Query("""
 SELECT a FROM Agenda a WHERE a.eliminado=false
 AND (:eventoId IS NULL OR a.eventoId=:eventoId)
 AND (:espacioId IS NULL OR a.espacioId=:espacioId)
 AND (:conSesion=false OR EXISTS(
   SELECT s.id FROM SesionAgenda s WHERE s.agendaId=a.id AND s.eliminado=false
   AND (:desde IS NULL OR s.fecha>=:desde) AND (:hasta IS NULL OR s.fecha<=:hasta)
   AND (:hora IS NULL OR (s.horaInicio<=:hora AND s.horaFin>:hora))
   AND (:inicio IS NULL OR (s.horaInicio<:fin AND s.horaFin>:inicio))
 ))
 ORDER BY a.id
 """)
 List<Agenda> filtrar(@Param("eventoId") Long eventoId,@Param("espacioId") Long espacioId,
   @Param("conSesion") boolean conSesion,
   @Param("desde") LocalDate desde,@Param("hasta") LocalDate hasta,
   @Param("hora") java.time.LocalTime hora,
   @Param("inicio") java.time.LocalTime inicio,@Param("fin") java.time.LocalTime fin);

 @Query("""
 SELECT a FROM Agenda a WHERE a.eliminado=false
 AND (:eventoId IS NULL OR a.eventoId=:eventoId) AND (:espacioId IS NULL OR a.espacioId=:espacioId)
 AND (:fecha IS NULL OR EXISTS(SELECT s.id FROM SesionAgenda s WHERE s.agendaId=a.id AND s.eliminado=false AND s.fecha=:fecha))
 ORDER BY a.id
 """)
 List<Agenda> buscarVisibles(@Param("eventoId")Long eventoId,@Param("espacioId")Long espacioId,@Param("fecha")LocalDate fecha);
}

