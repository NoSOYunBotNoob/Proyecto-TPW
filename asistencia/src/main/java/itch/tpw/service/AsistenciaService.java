package itch.tpw.service;
import itch.tpw.client.EventoClient;
import java.util.HashMap;
import java.util.Map;
import itch.tpw.dto.AsistenciaDto;
import itch.tpw.security.Identidad;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import itch.tpw.dto.ConteoAsistenciaDto;
import itch.tpw.dto.ResumenAsistenciaDto;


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

    boolean puedeGestionarEvento(Long eventoId);
    boolean puedeAccederAsistencia(Long id, boolean lectura);
    boolean puedeConsultarAsistenciaEvento(Long eventoId, Long estudianteId);
    void validarSolicitudAsistencia(AsistenciaDto dto, boolean alta);
    List<AsistenciaDto> filtrarAsistencias(List<AsistenciaDto> filas);
}
