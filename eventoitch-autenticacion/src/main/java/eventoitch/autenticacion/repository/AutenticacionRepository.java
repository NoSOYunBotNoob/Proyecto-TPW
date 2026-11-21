package eventoitch.autenticacion.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.autenticacion.entity.Autenticacion;

public interface AutenticacionRepository extends JpaRepository<Autenticacion, Long>{
	Optional<Autenticacion> findByUsername(String username);
	Optional<Autenticacion> findByUsuarioId(Long usuarioId);
	Boolean existsByUsername(String username);
	Boolean existsByUsuarioId(Long usuarioId);
}
