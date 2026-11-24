package com.eventoitchqr.service;
import java.util.List;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import com.eventoitchqr.dto.*;
public interface QrService {
 List<CodigoQrDto> listar();
 List<CodigoQrDto> listarPorEvento(Long eventoId);
 List<CodigoQrDto> listarPorAgenda(Long agendaId);
 List<CodigoQrResumenDto> buscar(Long eventoId, Long agendaId, LocalDate fechaEvento, Pageable pagina);
 CodigoQrDto obtener(Long id);
 CodigoQrGeneradoDto crear(CodigoQrRequestDto dto);
 CodigoQrGeneradoDto actualizar(Long id,CodigoQrRequestDto dto);
 void eliminar(Long id);UsoQrDto validarYUsar(ValidarQrRequestDto dto);byte[] obtenerImagen(Long id);
 List<CodigoQrDto> generarEvento(Long eventoId);
}
