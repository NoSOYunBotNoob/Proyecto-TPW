
package com.eventoitch.clima.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.eventoitch.clima.model.CondicionClimatica;

@Repository
public interface CondicionClimaticaRepository
        extends JpaRepository<CondicionClimatica, Long> {

    Optional<CondicionClimatica> findByCodigoExterno(String codigoExterno);

}
