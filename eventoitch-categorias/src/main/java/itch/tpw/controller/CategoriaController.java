
package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import itch.tpw.dto.request.CategoriaRequestDto;
import itch.tpw.dto.request.CategoriaUpdateDto;
import itch.tpw.dto.response.CategoriaResponseDto;
import itch.tpw.service.CategoriaService;
import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/api/categoria")
public class CategoriaController {

    private CategoriaService categoriaService;

    // Crear una categoría o reactivar una existente
    @PostMapping
    public ResponseEntity<CategoriaResponseDto> createCategoria(
            @RequestBody CategoriaRequestDto categoriaRequestDto) {

        CategoriaResponseDto saveCategoria =
                categoriaService.createCategoria(categoriaRequestDto);

        return new ResponseEntity<>(
                saveCategoria,
                HttpStatus.CREATED);
    }

    // Buscar una categoría por ID
    @GetMapping("/{id}")
    public ResponseEntity<CategoriaResponseDto> getCategoriaById(
            @PathVariable("id") Long categoriaId) {

        CategoriaResponseDto categoriaDto =
                categoriaService.getCategoriaById(categoriaId);

        return ResponseEntity.ok(categoriaDto);
    }
    


	@GetMapping("/buscar")
	public ResponseEntity<List<CategoriaResponseDto>> getCategoriasByNombre(
	        @RequestParam("nombre") String nombre) {
	
	    List<CategoriaResponseDto> categorias =
	            categoriaService.getCategoriasByNombre(nombre);
	
	    return ResponseEntity.ok(categorias);
	}
		


    // Mostrar todas las categorías activas
    @GetMapping
    public ResponseEntity<List<CategoriaResponseDto>> getAllCategorias() {

        List<CategoriaResponseDto> categorias =
                categoriaService.getAllCategorias();

        return ResponseEntity.ok(categorias);
    }

    // Actualizar una categoría
    @PutMapping("/{id}")
    public ResponseEntity<CategoriaResponseDto> updateCategoria(
            @PathVariable("id") Long categoriaId,
            @RequestBody CategoriaUpdateDto categoriaUpdateDto) {

        CategoriaResponseDto categoriaDto =
                categoriaService.updateCategoria(
                        categoriaId,
                        categoriaUpdateDto);

        return ResponseEntity.ok(categoriaDto);
    }

    // Desactivar una categoría (eliminación lógica)
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCategoria(
            @PathVariable("id") Long categoriaId) {

        categoriaService.deleteCategoria(categoriaId);

        return ResponseEntity.ok(
                "Categoría desactivada correctamente con el id "
                + categoriaId);
    }
}


