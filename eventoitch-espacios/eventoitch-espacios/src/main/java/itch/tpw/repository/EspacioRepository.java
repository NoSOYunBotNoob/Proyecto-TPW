
package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import itch.tpw.entity.Espacio;
import itch.tpw.enums.EstadoEspacio;

public interface EspacioRepository
        extends JpaRepository<Espacio, Long> {

    // Buscar por nombre 
    Optional<Espacio> findByNombreIgnoreCase(String nombre);
    
    // Buscar nombre por palabra o letra
    List<Espacio> findByNombreContainingIgnoreCaseAndEstatusTrue(
            String nombre);

    // Listar espacios activos
    List<Espacio> findByEstatusTrue();
    
    boolean existsByTipo_IdAndEstatusTrue(Long tipoId);
    
 // Busquedas por nombres de espacios
    @Query("""
            SELECT e FROM Espacio e
            WHERE e.estatus = true
            AND e.tipo.estatus = true
            AND LOWER(REPLACE(e.tipo.nombre, '_', ' '))
                LIKE LOWER(CONCAT('%', :nombreTipo, '%'))
            """)
    List<Espacio> buscarEspaciosPorTipo(
            @Param("nombreTipo") String nombreTipo);

    //Buscar espacios activos o inactivos
    List<Espacio> findByEstatus(Boolean estatus);

    //Buscar espacios activos por estado
    List<Espacio> findByEstadoAndEstatusTrue(
            EstadoEspacio estado);
}
