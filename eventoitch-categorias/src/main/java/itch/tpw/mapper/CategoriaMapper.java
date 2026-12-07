package itch.tpw.mapper;

import itch.tpw.dto.request.CategoriaRequestDto;
import itch.tpw.dto.request.CategoriaUpdateDto;
import itch.tpw.dto.response.CategoriaResponseDto;
import itch.tpw.entity.Categoria;

public class CategoriaMapper {

	public static CategoriaRequestDto mapToCategoriaRequestDto(Categoria categoria) {
		return new CategoriaRequestDto(
				
				categoria.getNombre(),
				categoria.getDescripcion(),
				categoria.getColorIdentificador()
				);
	}
	
	public static void updateCategoria(Categoria categoria, CategoriaUpdateDto categoriaUpdateDto){
				categoria.setNombre(categoriaUpdateDto.getNombre());
				categoria.setDescripcion(categoriaUpdateDto.getDescripcion());
				categoria.setColorIdentificador(categoriaUpdateDto.getColorIdentificador());
	}
	
	public static CategoriaResponseDto mapToCategoriaResponseDto(Categoria categoria) {
		return new CategoriaResponseDto(
				categoria.getId(),
				categoria.getNombre(),
				categoria.getDescripcion(),
				categoria.getColorIdentificador(),
				categoria.getEstatus()
				);
	}
	
	public static Categoria mapToCategoria(CategoriaRequestDto categoriaRequestDto) {
		return new Categoria(
				null,
				categoriaRequestDto.getNombre(),
				categoriaRequestDto.getDescripcion(),
				categoriaRequestDto.getColorIdentificador(),
				true
				);
	}
}

