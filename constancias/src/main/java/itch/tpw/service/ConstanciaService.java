package itch.tpw.service;
import itch.tpw.client.EventoClient;
import java.util.HashMap;
import java.util.Map;
import itch.tpw.dto.ConstanciaDto;
import itch.tpw.security.Identidad;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;



public interface ConstanciaService {
    ConstanciaDto createConstancia(ConstanciaDto dto);

    ConstanciaDto getConstanciaById(Long id);

    List<ConstanciaDto> getAllConstancias();

    ConstanciaDto updateConstancia(Long id, ConstanciaDto dto);

    void deleteConstancia(Long id);

    List<ConstanciaDto> getConstanciasByEstudiante(Long idEstudiante);

    byte[] generarPdf(Long id);

    boolean puedeGestionarEvento(Long eventoId);
    boolean puedeAccederConstancia(Long id, boolean lectura);
    boolean puedeConsultarConstanciasEstudiante(Long estudianteId);
    void validarSolicitudConstancia(ConstanciaDto dto, boolean alta);
    List<ConstanciaDto> filtrarConstancias(List<ConstanciaDto> filas);
}
