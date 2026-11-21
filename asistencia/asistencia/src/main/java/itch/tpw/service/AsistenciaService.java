package itch.tpw.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import itch.tpw.dto.*;
import itch.tpw.entity.*;

public interface AsistenciaService {
    AsistenciaDto createAsistencia(AsistenciaDto dto);

    AsistenciaDto getAsistenciaById(Long id);

    List<AsistenciaDto> getAllAsistencias();

    AsistenciaDto updateAsistencia(Long id, AsistenciaDto dto);

    void deleteAsistencia(Long id);


    List<AsistenciaDto> getAsistenciasByEvento(Long idEvento);

    List<AsistenciaDto> getAsistenciasByEventoYEstudiante(Long idEvento, Long idEstudiante);

    ConteoAsistenciaDto getConteo(Long idEvento);

    ResumenAsistenciaDto getResumen(Long idEvento, Long idEstudiante);
}
