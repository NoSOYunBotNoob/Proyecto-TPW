
package itch.tpw.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.client.CategoriaClientDto;

@FeignClient(name = "eventoitch-categorias")
public interface CategoriaClient {
    @GetMapping("/api/categoria")
    java.util.List<CategoriaClientDto> listar();

    @GetMapping("/api/categoria/{id}")
    CategoriaClientDto getCategoriaById(
            @PathVariable("id") Long categoriaId);
}
