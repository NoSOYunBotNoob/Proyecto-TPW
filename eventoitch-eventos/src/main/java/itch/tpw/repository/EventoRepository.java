
package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import itch.tpw.entity.Evento;

public interface EventoRepository
        extends JpaRepository<Evento, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Evento e WHERE e.id = :id")
    Optional<Evento> bloquear(@Param("id") Long id);

    List<Evento> findByEstatusTrue();
    
     // Buscar titulo
    List<Evento> findByTituloContainingIgnoreCaseAndEstatusTrue(
            String titulo);
    
    Optional<Evento> findByTituloIgnoreCase(String titulo);
    
    //buscar eventos activos de los espacios
    List<Evento> findByEspacioIdInAndEstatusTrue(
            List<Long> espacioIds);
   
}
