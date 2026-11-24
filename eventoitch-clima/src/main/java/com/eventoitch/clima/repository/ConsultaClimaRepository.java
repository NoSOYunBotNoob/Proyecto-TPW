
package com.eventoitch.clima.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.eventoitch.clima.model.ConsultaClima;

@Repository
public interface ConsultaClimaRepository
        extends JpaRepository<ConsultaClima, Long> {

    List<ConsultaClima> findByEventoId(Long eventoId);

    List<ConsultaClima> findByCiudadContainingIgnoreCase(String ciudad);

    List<ConsultaClima> findByAlertaRiesgoTrue();

}
