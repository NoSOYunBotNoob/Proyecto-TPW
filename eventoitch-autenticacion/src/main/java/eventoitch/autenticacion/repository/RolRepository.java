package eventoitch.autenticacion.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.autenticacion.entity.Rol;

public interface RolRepository extends JpaRepository<Rol, Long>{
	Optional<Rol> findByNombre(String nombre);
	List<Rol> findByActivo(Boolean activo);
}
