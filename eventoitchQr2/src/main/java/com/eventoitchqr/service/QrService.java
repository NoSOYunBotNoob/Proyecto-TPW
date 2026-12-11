package com.eventoitchqr.service;
import com.eventoitchqr.dto.ValidarQrRequestDto;
import com.eventoitchqr.dto.CodigoQrRequestDto;
import com.eventoitchqr.dto.CodigoQrResumenDto;
import com.eventoitchqr.dto.CodigoQrDto;
import com.eventoitchqr.security.Identidad;
import java.util.List;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import com.eventoitchqr.dto.CodigoQrGeneradoDto;
import com.eventoitchqr.dto.UsoQrDto;
public interface QrService {
    List<CodigoQrDto> listar();
    List<CodigoQrDto> listarPorEvento(Long eventoId);
    List<CodigoQrDto> listarPorAgenda(Long agendaId);
    List<CodigoQrResumenDto> buscar(Long eventoId, Long agendaId, LocalDate fechaEvento, Pageable pagina);
    CodigoQrDto obtener(Long id);
    CodigoQrGeneradoDto crear(CodigoQrRequestDto dto);
    CodigoQrGeneradoDto actualizar(Long id, CodigoQrRequestDto dto);
    void eliminar(Long id);
    UsoQrDto validarYUsar(ValidarQrRequestDto dto);
    byte[] obtenerImagen(Long id);
    List<CodigoQrDto> generarEvento(Long eventoId);

    boolean puedeGestionarEvento(Long eventoId);
    boolean puedeConsultarQrEvento(Long eventoId, Long agendaId);
    boolean puedeConsultarQrAgenda(Long agendaId);
    boolean puedeAccederQr(Long id, boolean lectura);
    boolean puedeEscanearComo(Long estudianteId);
    void validarSolicitudCodigo(CodigoQrRequestDto dto);
    void validarSolicitanteQr(ValidarQrRequestDto dto);
    List<CodigoQrDto> filtrarCodigos(List<CodigoQrDto> filas);
    List<CodigoQrResumenDto> filtrarResumenesQr(List<CodigoQrResumenDto> filas);
}
