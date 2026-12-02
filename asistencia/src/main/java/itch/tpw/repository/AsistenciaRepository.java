package itch.tpw.repository;

import java.time.LocalDate;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import itch.tpw.entity.*;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {

    List<Asistencia> findByEstatus(Integer estatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Asistencia> findByIdEventoAndIdEstudianteAndFechaAsistencia(
        Long idEvento, Long idEstudiante, LocalDate fechaAsistencia);

    List<Asistencia> findByIdEventoAndEstatus(Long idEvento, Integer estatus);

    List<Asistencia> findByIdEventoAndIdEstudianteAndEstatus(Long idEvento, Long idEstudiante, Integer estatus);

    // estudiantes distintos que asistieron al menos un dia (ya no es 1 registro por estudiante)
    @Query("SELECT COUNT(DISTINCT a.idEstudiante) FROM Asistencia a WHERE a.idEvento = :idEvento AND a.asistio = :asistio AND a.estatus = :estatus")
    long countByIdEventoAndAsistioAndEstatus(@Param("idEvento") Long idEvento, @Param("asistio") Boolean asistio, @Param("estatus") Integer estatus);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Asistencia> findBySesionIdAndIdEstudiante(Long sesionId, Long idEstudiante);

    List<Asistencia> findByIdEventoAndIdEstudianteAndSesionIdIsNull(
        Long idEvento, Long idEstudiante);
}
