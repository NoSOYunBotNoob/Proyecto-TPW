
package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tpw.entity.TipoEspacio;

public interface TipoEspacioRepository
        extends JpaRepository<TipoEspacio, Long> {

    Optional<TipoEspacio> findByNombreIgnoreCase(String nombre);

    List<TipoEspacio> findByEstatusTrue();

    List<TipoEspacio> findByNombreContainingIgnoreCaseAndEstatusTrue(
            String nombre);
}
