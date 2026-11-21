package eventoitch.usuarios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.usuarios.entity.Estudiante;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long>{
	List<Estudiante> findByUsuarioEstatus(Boolean estatus);
	boolean existsByNumeroControl(String numeroControl);
	boolean existsByNumeroControlAndUsuarioIdNot(String numeroControl, Long usuarioId);
}
