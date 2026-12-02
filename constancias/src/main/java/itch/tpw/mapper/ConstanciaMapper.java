package itch.tpw.mapper;

import itch.tpw.dto.ConstanciaDto;
import itch.tpw.entity.Constancia;

public class ConstanciaMapper {

    public static ConstanciaDto mapToConstanciaDto(Constancia constancia) {
        return new ConstanciaDto(
                constancia.getId(),
                constancia.getIdEstudiante(),
                constancia.getIdEvento(),
                constancia.getFolioUnico(),
                constancia.getFechaEmision(),
                constancia.getUrlDocumentoPdf(),
                constancia.getPlantillaUsada(),
                constancia.getNombreEstudiante(),
                constancia.getTituloEvento(),
                constancia.getEstatus()
        );
    }

    public static Constancia mapToConstancia(ConstanciaDto dto) {
        var constancia=new Constancia();
        constancia.setId(dto.getId());
        constancia.setIdEstudiante(dto.getIdEstudiante());
        constancia.setIdEvento(dto.getIdEvento());
        constancia.setFolioUnico(dto.getFolioUnico());
        constancia.setFechaEmision(dto.getFechaEmision());
        constancia.setUrlDocumentoPdf(dto.getUrlDocumentoPdf());
        constancia.setPlantillaUsada(dto.getPlantillaUsada());
        constancia.setNombreEstudiante(dto.getNombreEstudiante());
        constancia.setTituloEvento(dto.getTituloEvento());
        constancia.setEstatus(dto.getEstatus());
        return constancia;
    }
}