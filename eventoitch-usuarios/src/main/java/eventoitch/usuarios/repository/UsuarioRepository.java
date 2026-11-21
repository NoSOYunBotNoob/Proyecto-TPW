package eventoitch.usuarios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.usuarios.entity.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>{
	List<Usuario> findByEstatus(Boolean estatus);
	List<Usuario> findByNombre(String nombre);
	List<Usuario> findByEmail(String email);
	Optional<Usuario> findFirstByEmail(String email);
	List<Usuario> findByTelefono(String telefono);
	boolean existsByEmail(String email);
	boolean existsByEmailAndUsuarioIdNot(String email, Long usuarioId);
}
