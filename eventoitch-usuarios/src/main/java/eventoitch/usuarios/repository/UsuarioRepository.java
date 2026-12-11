package eventoitch.usuarios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.TipoUsuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from Usuario u where u.usuarioId = :id")
    Optional<Usuario> buscarParaFoto(@org.springframework.data.repository.query.Param("id") Long id);


	List<Usuario> findByEstatus(Boolean estatus);

	List<Usuario> findByNombre(String nombre);

	List<Usuario> findByEmail(String email);

	List<Usuario> findByTelefono(String telefono);

	List<Usuario> findByTipoUsuarioInAndEstatus(List<TipoUsuario> tiposUsuario, Boolean estatus);

	Optional<Usuario> findByUsuarioIdAndEstatus(Long usuarioId, Boolean estatus);

	List<Usuario> findByNombreAndEstatus(String nombre, Boolean estatus);

	List<Usuario> findByEmailAndEstatus(String email, Boolean estatus);

	List<Usuario> findByTelefonoAndEstatus(String telefono, Boolean estatus);

	Optional<Usuario> findFirstByEmail(String email);

	Optional<Usuario> findFirstByEmailIgnoreCase(String email);

	boolean existsByEmail(String email);

	boolean existsByEmailAndUsuarioIdNot(String email, Long usuarioId);

	boolean existsByEmailIgnoreCaseAndUsuarioIdNot(String email, Long usuarioId);
}
