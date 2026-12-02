
package itch.tpw.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.client.UsuarioClientDto;

@FeignClient(name = "eventoitch-usuarios", url = "${USUARIOS_URL:http://localhost:7071}")
public interface UsuarioClient {

    @GetMapping("/api/usuarios/internal/{id}")
    UsuarioClientDto getUsuarioById(
            @PathVariable("id") Long usuarioId);
}


