package com.eventoitch.service;
import java.util.List;
import org.springframework.data.domain.Pageable;
import com.eventoitch.entity.EstadoInscripcion;
import com.eventoitch.dto.InscripcionDto;
public interface InscripcionService {
    default InscripcionDto buscar(Long eventoId,Long estudianteId) { return buscar(eventoId,estudianteId,null); }
    InscripcionDto buscar(Long eventoId,Long estudianteId,Long agendaId);
    default List<InscripcionDto> listar() { return listar(null, null, null); }
    default List<InscripcionDto> listar(Long eventoId, Long estudianteId, EstadoInscripcion estado) {
        return listar(eventoId, estudianteId, estado, null, Pageable.unpaged());
    }
    List<InscripcionDto> listar(Long eventoId, Long estudianteId, EstadoInscripcion estado,
                               Long agendaId, Pageable pagina);
    InscripcionDto obtener(Long id);
    InscripcionDto crear(InscripcionDto dto);
    InscripcionDto actualizar(Long id, InscripcionDto dto);
    void eliminar(Long id);

    boolean puedeGestionarEvento(Long eventoId);
    boolean puedeAccederInscripcion(Long id, boolean permitePropia);
    boolean puedeConsultarInscripcion(Long id);
    boolean puedeConsultarInscripcionesEvento();
    boolean puedeConsultarAlumno(Long estudianteId);
    boolean puedeBuscarInscripcion(Long estudianteId, Long eventoId);
    void validarSolicitudInscripcion(InscripcionDto dto, boolean modificacion);
    List<InscripcionDto> filtrarInscripciones(List<InscripcionDto> filas);
}
