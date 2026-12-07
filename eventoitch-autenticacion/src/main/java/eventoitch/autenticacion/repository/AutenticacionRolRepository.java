package eventoitch.autenticacion.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.autenticacion.entity.AutenticacionRol;
import eventoitch.autenticacion.entity.AutenticacionRolId;

public interface AutenticacionRolRepository extends JpaRepository<AutenticacionRol, AutenticacionRolId>{
	List<AutenticacionRol> findByAutenticacion_Id(Long autenticacionId);
}
