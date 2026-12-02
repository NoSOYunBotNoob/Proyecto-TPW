package itch.tpw.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import itch.tpw.dto.*;
import itch.tpw.entity.*;

public interface ConstanciaService {
    ConstanciaDto createConstancia(ConstanciaDto dto);

    ConstanciaDto getConstanciaById(Long id);

    List<ConstanciaDto> getAllConstancias();

    ConstanciaDto updateConstancia(Long id, ConstanciaDto dto);

    void deleteConstancia(Long id);

    List<ConstanciaDto> getConstanciasByEstudiante(Long idEstudiante);

    byte[] generarPdf(Long id);
}
