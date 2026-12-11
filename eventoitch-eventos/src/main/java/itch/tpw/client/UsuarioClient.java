
package itch.tpw.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.client.UsuarioClientDto;

@FeignClient(name = "eventoitch-usuarios")
public interface UsuarioClient {

    @GetMapping("/api/usuarios/organizadores/{id}")
    UsuarioClientDto getUsuarioById(
            @PathVariable("id") Long usuarioId);
}


