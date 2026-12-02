
package itch.tpw.service;

import java.util.List;

import itch.tpw.dto.request.CategoriaRequestDto;
import itch.tpw.dto.request.CategoriaUpdateDto;
import itch.tpw.dto.response.CategoriaResponseDto;

public interface CategoriaService {

    // Registrar una categoría o reactivar una existente
    CategoriaResponseDto createCategoria(
            CategoriaRequestDto categoriaRequestDto);

    // Buscar una categoría por ID
    CategoriaResponseDto getCategoriaById(Long categoriaId);
    
    //Buscar por nombre
	List<CategoriaResponseDto> getCategoriasByNombre(String nombre);


    // Mostrar todas las categorías activas
    List<CategoriaResponseDto> getAllCategorias();

    // Actualizar una categoría
    CategoriaResponseDto updateCategoria(
            Long categoriaId,
            CategoriaUpdateDto categoriaUpdateDto);

    // Desactivar una categoría (eliminación lógica)
    void deleteCategoria(Long categoriaId);

}
