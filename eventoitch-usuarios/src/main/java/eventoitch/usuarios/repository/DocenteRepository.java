package eventoitch.usuarios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import eventoitch.usuarios.entity.Docente;

public interface DocenteRepository extends JpaRepository<Docente, Long>{
	List<Docente> findByUsuarioEstatus(Boolean estatus);
	boolean existsByRfc(String rfc);
	boolean existsByRfcAndUsuarioIdNot(String rfc, Long usuarioId);
}
