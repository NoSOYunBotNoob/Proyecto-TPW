
package itch.tpw.mapper;

import itch.tpw.dto.request.EspacioRequestDto;
import itch.tpw.dto.request.EspacioUpdateDto;
import itch.tpw.dto.response.EspacioResponseDto;
import itch.tpw.entity.Espacio;
import itch.tpw.entity.TipoEspacio;

public class EspacioMapper {

    // Convertir Entity a ResponseDto
    public static EspacioResponseDto mapToEspacioResponseDto(
            Espacio espacio) {

        return new EspacioResponseDto(
                espacio.getId(),
                espacio.getNombre(),
                espacio.getFotoLugar(),
                espacio.getTipo().getId(),
                espacio.getTipo().getNombre(),
                espacio.getCapacidad(),
                espacio.getEsAlAireLibre(),
                espacio.getUbicacionFisica(),
                espacio.getEstado(),
                espacio.getEstatus()
        );
    }

    // Convertir RequestDto a Entity
    public static Espacio mapToEspacio(
            EspacioRequestDto espacioRequestDto,
            TipoEspacio tipoEspacio) {

        return new Espacio(
                null,
                espacioRequestDto.getNombre(),
                null,
                tipoEspacio,
                espacioRequestDto.getCapacidad(),
                espacioRequestDto.getEsAlAireLibre(),
                espacioRequestDto.getUbicacionFisica(),
                espacioRequestDto.getEstado(),
                true
        );
    }

    // Actualizar una entidad existente
    public static void updateEspacio(
            Espacio espacio,
            EspacioUpdateDto espacioUpdateDto,
            TipoEspacio tipoEspacio) {

        espacio.setNombre(
                espacioUpdateDto.getNombre());

        espacio.setTipo(tipoEspacio);

        espacio.setCapacidad(
                espacioUpdateDto.getCapacidad());

        espacio.setEsAlAireLibre(
                espacioUpdateDto.getEsAlAireLibre());

        espacio.setUbicacionFisica(
                espacioUpdateDto.getUbicacionFisica());

        espacio.setEstado(
                espacioUpdateDto.getEstado());
    }
}
