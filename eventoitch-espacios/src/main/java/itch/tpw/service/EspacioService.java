
package itch.tpw.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import itch.tpw.dto.request.EspacioRequestDto;
import itch.tpw.dto.request.EspacioUpdateDto;
import itch.tpw.dto.response.EspacioResponseDto;

public interface EspacioService {

    // Crear un espacio 
    EspacioResponseDto createEspacio(
            EspacioRequestDto espacioRequestDto);

    // Buscar un espacio por ID
    EspacioResponseDto getEspacioById(Long espacioId);
    

    //Guardar o actualizar la foto del espacio
    EspacioResponseDto actualizarFotoEspacio(
            Long espacioId,
            MultipartFile fotoLugar);

    // mostar la foto
    byte[] getFotoEspacio(Long espacioId);

    
    //Buscar por nombre
    List<EspacioResponseDto> getEspaciosByNombre(String nombre);


    // Mostrar todos los espacios activos
    List<EspacioResponseDto> getAllEspacios();
    
    //Buscar por nombre del tipo
    List<EspacioResponseDto> getEspaciosByTipo(
            String nombreTipo);

    // Buscar por estatus
    List<EspacioResponseDto> getEspaciosByEstatus(
            Boolean activo);

    // Buscar por estado
    List<EspacioResponseDto> getEspaciosByEstado(
            String estado);

    // Actualizar un espacio
    EspacioResponseDto updateEspacio(
            Long espacioId,
            EspacioUpdateDto espacioUpdateDto);

    // Desactivar un espacio
    void deleteEspacio(Long espacioId);
}
