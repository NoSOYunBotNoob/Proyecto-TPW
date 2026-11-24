package com.eventoitchagenda.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "${microservicios.espacios.nombre:espacios}", url = "${microservicios.espacios.url:}")
public interface EspacioClient {
    @GetMapping("${microservicios.espacios.endpoint:/api/espacios}/{id}")
    Espacio obtener(@PathVariable("id") Long id);

    @GetMapping("${microservicios.espacios.endpoint:/api/espacios}")
    java.util.List<Espacio> listar();

    /** #Pendiente: estatus 1 = activo, estado DISPONIBLE/MANTENIMIENTO. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Espacio(Long id, String estado, Integer estatus, String nombre) {
        public Espacio(Long id, String estado, Integer estatus) { this(id,estado,estatus,null); }
    }
}

