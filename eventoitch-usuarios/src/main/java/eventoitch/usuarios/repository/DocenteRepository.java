package eventoitch.usuarios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.usuarios.entity.Docente;

public interface DocenteRepository extends JpaRepository<Docente, Long> {

	List<Docente> findByUsuarioEstatus(Boolean estatus);

	Optional<Docente> findByUsuarioIdAndUsuarioEstatus(Long usuarioId, Boolean estatus);

	Optional<Docente> findByRfc(String rfc);

	Optional<Docente> findByRfcIgnoreCase(String rfc);

	boolean existsByRfc(String rfc);

	boolean existsByRfcAndUsuarioIdNot(String rfc, Long usuarioId);

	boolean existsByRfcIgnoreCaseAndUsuarioIdNot(String rfc, Long usuarioId);
}
