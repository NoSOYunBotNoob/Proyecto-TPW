package com.eventoitch.repository;

import java.util.List;
import java.util.Optional;
import com.eventoitch.entity.EstadoSolicitudParticipacion;
import com.eventoitch.entity.SolicitudParticipacion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudParticipacionRepository extends JpaRepository<SolicitudParticipacion, Long> {
    Optional<SolicitudParticipacion> findByAgendaIdAndSolicitanteId(Long agendaId, Long solicitanteId);
    boolean existsByAgendaIdAndSolicitanteIdAndEstado(Long agendaId, Long solicitanteId,
            EstadoSolicitudParticipacion estado);
    List<SolicitudParticipacion> findBySolicitanteIdOrderByFechaSolicitudDescIdDesc(Long solicitanteId, Pageable pagina);
    @Query("select s from SolicitudParticipacion s where s.eventoId=:eventoId and (:estado is null or s.estado=:estado) order by s.fechaSolicitud,s.id")
    List<SolicitudParticipacion> porEvento(@Param("eventoId") Long eventoId,
            @Param("estado") EstadoSolicitudParticipacion estado, Pageable pagina);
    @Query("select s.eventoId from SolicitudParticipacion s where s.id=:id")
    Optional<Long> eventoDe(@Param("id") Long id);
}
