package eventoitch.autenticacion.repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.autenticacion.entity.Autenticacion;

public interface AutenticacionRepository extends JpaRepository<Autenticacion, Long>{
    @Query("select distinct a.usuarioId from Autenticacion a join a.autenticacionRoles ar join ar.rol r where a.aprobada = true and r.activo = true and r.nombre in ('ROLE_ORGANIZADOR', 'ROLE_ADMINISTRADOR')")
    List<Long> buscarOrganizadoresAprobados();

	Optional<Autenticacion> findByUsername(String username);
	Optional<Autenticacion> findByUsuarioId(Long usuarioId);
	Boolean existsByUsername(String username);
	Boolean existsByUsuarioId(Long usuarioId);
}
