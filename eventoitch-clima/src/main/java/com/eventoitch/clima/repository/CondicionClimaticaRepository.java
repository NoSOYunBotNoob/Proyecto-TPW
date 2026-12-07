
package com.eventoitch.clima.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.eventoitch.clima.model.CondicionClimatica;

@Repository
public interface CondicionClimaticaRepository
        extends JpaRepository<CondicionClimatica, Long> {

    Optional<CondicionClimatica> findByCodigoExterno(String codigoExterno);

    // MySQL local: conserva IDs y textos existentes, incluso ante arranques concurrentes.
    @Modifying
    @Query(value="""
        INSERT INTO condiciones_climaticas (codigo_externo,nombre,descripcion)
        VALUES (:codigo,:nombre,:descripcion)
        ON DUPLICATE KEY UPDATE codigo_externo=:codigo
        """,nativeQuery=true)
    int insertarSiAusente(@Param("codigo") String codigo,@Param("nombre") String nombre,
        @Param("descripcion") String descripcion);

}
