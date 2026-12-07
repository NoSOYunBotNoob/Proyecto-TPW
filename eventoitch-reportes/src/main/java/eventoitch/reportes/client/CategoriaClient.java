package eventoitch.reportes.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import eventoitch.reportes.dto.client.CategoriaClientDto;

@FeignClient(name="eventoitch-categorias")
public interface CategoriaClient {

	@GetMapping("/api/categoria")
	List<CategoriaClientDto> listar();

	@GetMapping("/api/categoria/{id}")
	CategoriaClientDto obtener(@PathVariable("id") Long id);
}
