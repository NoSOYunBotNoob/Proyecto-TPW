package eventoitch.usuarios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.usuarios.entity.Estudiante;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {

	List<Estudiante> findByUsuarioEstatus(Boolean estatus);

	Optional<Estudiante> findByUsuarioIdAndUsuarioEstatus(Long usuarioId, Boolean estatus);

	Optional<Estudiante> findByNumeroControl(String numeroControl);

	boolean existsByNumeroControl(String numeroControl);

	boolean existsByNumeroControlAndUsuarioIdNot(String numeroControl, Long usuarioId);
}
