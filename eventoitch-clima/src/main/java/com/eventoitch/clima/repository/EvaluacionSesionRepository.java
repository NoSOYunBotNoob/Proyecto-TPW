package com.eventoitch.clima.repository;
import com.eventoitch.clima.model.EvaluacionSesion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EvaluacionSesionRepository extends JpaRepository<EvaluacionSesion,Long> {
    Optional<EvaluacionSesion> findByClave(String clave);
}
