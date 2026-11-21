
package itch.tpw.service.implement;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.dto.request.CategoriaRequestDto;
import itch.tpw.dto.request.CategoriaUpdateDto;
import itch.tpw.dto.response.CategoriaResponseDto;
import itch.tpw.entity.Categoria;
import itch.tpw.mapper.CategoriaMapper;
import itch.tpw.repository.CategoriaRepository;
import itch.tpw.service.CategoriaService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoriaServiceImplement implements CategoriaService {

    private final CategoriaRepository categoriaRepository;

    // Crear una categoría o reactivar una existente
    @Override
    public CategoriaResponseDto createCategoria(
            CategoriaRequestDto categoriaRequestDto) {

        String nombre = categoriaRequestDto.getNombre();

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de la categoría es obligatorio");
        }

        // Buscar si ya existe una categoría con ese nombre
        Categoria categoriaExistente = categoriaRepository
                .findByNombreIgnoreCase(nombre.trim())
                .orElse(null);

        if (categoriaExistente != null) {

            // no permitir duplicados
            if (Boolean.TRUE.equals(categoriaExistente.getEstatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La categoría ya existe y está activa");
            }

            categoriaExistente.setNombre(nombre.trim());
            categoriaExistente.setDescripcion(
                    categoriaRequestDto.getDescripcion());
            categoriaExistente.setColorIdentificador(
                    categoriaRequestDto.getColorIdentificador());
            categoriaExistente.setEstatus(true);

            Categoria categoriaReactivada =
                    categoriaRepository.save(categoriaExistente);

            return CategoriaMapper.mapToCategoriaResponseDto(
                    categoriaReactivada);
        }

        // Si no existe, crear una categoría nueva
        Categoria categoria = CategoriaMapper
                .mapToCategoria(categoriaRequestDto);

        categoria.setNombre(nombre.trim());
        categoria.setEstatus(true);

        Categoria saveCategoria =
                categoriaRepository.save(categoria);

        return CategoriaMapper.mapToCategoriaResponseDto(
                saveCategoria);
    }

    // Buscar una categoría activa por ID
    @Override
    public CategoriaResponseDto getCategoriaById(Long categoriaId) {

        Categoria categoria = categoriaRepository
                .findById(categoriaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La categoría no existe con el id " + categoriaId));

        if (!Boolean.TRUE.equals(categoria.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La categoría está inactiva");
        }

        return CategoriaMapper.mapToCategoriaResponseDto(categoria);
    }
    

	@Override
	public List<CategoriaResponseDto> getCategoriasByNombre(
	        String nombre) {
	
	    if (nombre == null || nombre.isBlank()) {
	        throw new ResponseStatusException(
	                HttpStatus.BAD_REQUEST,
	                "El nombre de búsqueda es obligatorio");
	    }
	
	    List<Categoria> categorias = categoriaRepository
	            .findByNombreContainingIgnoreCaseAndEstatusTrue(
	                    nombre.trim());
	
	    return categorias.stream()
	            .map(CategoriaMapper::mapToCategoriaResponseDto)
	            .toList();
	}


    // Obtener todas las categorías activas
    @Override
    public List<CategoriaResponseDto> getAllCategorias() {

        List<Categoria> categorias =
                categoriaRepository.findByEstatusTrue();

        return categorias.stream()
                .map(CategoriaMapper::mapToCategoriaResponseDto)
                .collect(Collectors.toList());
    }

    // Actualizar una categoría
    @Override
    public CategoriaResponseDto updateCategoria(
            Long categoriaId,
            CategoriaUpdateDto categoriaUpdateDto) {

        Categoria categoria = categoriaRepository
                .findById(categoriaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La categoría no existe con el id " + categoriaId));

        if (!Boolean.TRUE.equals(categoria.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La categoría está inactiva");
        }

        String nombre = categoriaUpdateDto.getNombre();

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de la categoría es obligatorio");
        }

        // Validar que el nuevo nombre no pertenezca a otra categoría
        categoriaRepository.findByNombreIgnoreCase(nombre.trim())
                .ifPresent(existente -> {
                    if (!existente.getId().equals(categoriaId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ya existe otra categoría con ese nombre");
                    }
                });

        // Actualizar los campos mediante el Mapper
        CategoriaMapper.updateCategoria(
                categoria, categoriaUpdateDto);

        categoria.setNombre(nombre.trim());

        Categoria updateCategoria =
                categoriaRepository.save(categoria);

        return CategoriaMapper.mapToCategoriaResponseDto(
                updateCategoria);
    }

    // Eliminación lógica de una categoría
    @Override
    public void deleteCategoria(Long categoriaId) {

        Categoria categoria = categoriaRepository
                .findById(categoriaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La categoría no existe con el id " + categoriaId));

        if (!Boolean.TRUE.equals(categoria.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La categoría ya se encuentra inactiva");
        }

        categoria.setEstatus(false);

        categoriaRepository.save(categoria);
    }
}
