
package itch.tpw.mapper;

import itch.tpw.dto.request.TipoEspacioRequestDto;
import itch.tpw.dto.request.TipoEspacioUpdateDto;
import itch.tpw.dto.response.TipoEspacioResponseDto;
import itch.tpw.entity.TipoEspacio;

public class TipoEspacioMapper {

    public static TipoEspacioResponseDto mapToResponseDto(
            TipoEspacio tipo) {

        return new TipoEspacioResponseDto(
                tipo.getId(),
                tipo.getNombre(),
                tipo.getDescripcion(),
                tipo.getEstatus()
        );
    }

    public static TipoEspacio mapToTipoEspacio(
            TipoEspacioRequestDto dto) {

        return new TipoEspacio(
                null,
                dto.getNombre(),
                dto.getDescripcion(),
                true
        );
    }

    public static void updateTipoEspacio(
            TipoEspacio tipo,
            TipoEspacioUpdateDto dto) {

        tipo.setNombre(dto.getNombre());
        tipo.setDescripcion(dto.getDescripcion());
    }
}
