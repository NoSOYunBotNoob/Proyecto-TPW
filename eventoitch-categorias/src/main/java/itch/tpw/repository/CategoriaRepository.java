
package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tpw.entity.Categoria;

public interface CategoriaRepository
        extends JpaRepository<Categoria, Long> {

    // Buscar una categoría por nombre, sin importar mayúsculas
    Optional<Categoria> findByNombreIgnoreCase(String nombre);
    
    List<Categoria> findByNombreContainingIgnoreCaseAndEstatusTrue(
            String nombre);

    // Obtener únicamente las categorías activas
    List<Categoria> findByEstatusTrue();

}
