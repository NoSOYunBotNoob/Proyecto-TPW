
package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import itch.tpw.dto.client.EspacioClientDto;

@FeignClient(name = "eventoitch-espacios", url = "${ESPACIOS_URL:http://localhost:8082}")
public interface EspacioClient {

    // buscar espacio por ID
    @GetMapping("/api/espacio/{id}")
    EspacioClientDto getEspacioById(
            @PathVariable("id") Long espacioId);

    // buscar espacios por nombre 
    @GetMapping("/api/espacio/buscar")
    List<EspacioClientDto> getEspaciosByNombre(
            @RequestParam("nombre") String nombre);
}
