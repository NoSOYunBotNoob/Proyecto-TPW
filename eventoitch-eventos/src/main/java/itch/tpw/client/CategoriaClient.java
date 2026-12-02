
package itch.tpw.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.client.CategoriaClientDto;

@FeignClient(name = "eventoitch-categorias", url = "${CATEGORIAS_URL:http://localhost:8081}")
public interface CategoriaClient {

    @GetMapping("/api/categoria/{id}")
    CategoriaClientDto getCategoriaById(
            @PathVariable("id") Long categoriaId);
}
