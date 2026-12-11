package itch.tpw.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import itch.tpw.entity.*;

public interface ConstanciaRepository extends JpaRepository<Constancia, Long> {

    List<Constancia> findByEstatus(Integer estatus);

    Optional<Constancia> findByIdEstudianteAndIdEvento(Long idEstudiante, Long idEvento);

    List<Constancia> findByIdEstudianteAndEstatus(Long idEstudiante, Integer estatus);

}
