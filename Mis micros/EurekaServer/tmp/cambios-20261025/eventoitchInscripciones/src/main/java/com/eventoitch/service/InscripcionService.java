package com.eventoitch.service;
import java.util.List;
import com.eventoitch.dto.InscripcionDto;
public interface InscripcionService {
    InscripcionDto buscar(Long eventoId,Long estudianteId);
    default List<InscripcionDto> listar() { return listar(null, null, null); }
    List<InscripcionDto> listar(Long eventoId, Long estudianteId, com.eventoitch.entity.EstadoInscripcion estado);
    InscripcionDto obtener(Long id);
    InscripcionDto crear(InscripcionDto dto);
    InscripcionDto actualizar(Long id, InscripcionDto dto);
    void eliminar(Long id);
}

