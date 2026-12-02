
package itch.tpw.service;

import java.util.List;

import itch.tpw.dto.request.TipoEspacioRequestDto;
import itch.tpw.dto.request.TipoEspacioUpdateDto;
import itch.tpw.dto.response.TipoEspacioResponseDto;

public interface TipoEspacioService {

    TipoEspacioResponseDto createTipoEspacio(
            TipoEspacioRequestDto dto);

    TipoEspacioResponseDto getTipoEspacioById(Long id);

    List<TipoEspacioResponseDto> getAllTiposEspacio();

    List<TipoEspacioResponseDto> getTiposByNombre(String nombre);

    TipoEspacioResponseDto updateTipoEspacio(
            Long id, TipoEspacioUpdateDto dto);

    void deleteTipoEspacio(Long id);
}
