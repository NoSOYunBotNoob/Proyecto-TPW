package com.eventoitchagenda.repository;
import com.eventoitchagenda.entity.DestinatarioAviso;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DestinatarioAvisoRepository extends JpaRepository<DestinatarioAviso,Long> {
    List<DestinatarioAviso> findByAvisoIdAndEntregadoFalseOrderById(Long avisoId,Pageable pagina);
    boolean existsByAvisoIdAndEntregadoFalse(Long avisoId);
}
