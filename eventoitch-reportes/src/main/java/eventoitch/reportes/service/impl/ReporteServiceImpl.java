package eventoitch.reportes.service.impl;

import java.util.List;
import java.util.function.Supplier;
import eventoitch.reportes.client.EventoClient;
import eventoitch.reportes.client.InscripcionClient;
import eventoitch.reportes.dto.client.EventoClientDto;
import eventoitch.reportes.dto.client.InscripcionClientDto;
import eventoitch.reportes.dto.request.ReporteFiltroDto;
import eventoitch.reportes.dto.response.*;
import eventoitch.reportes.security.Identidad;
import eventoitch.reportes.service.ReporteService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ReporteServiceImpl implements ReporteService {
    private final EventoClient eventoClient;
    private final InscripcionClient inscripcionClient;
    private final AgregacionReportesService agregacion;

    @Override
    public ReporteEventosDto generarReporteEventos(ReporteFiltroDto filtro) {
        return ejecutar(() -> agregacion.eventos(filtro,eventosFiltrados(filtro,null)));
    }

    @Override
    public ReporteInscripcionesDto generarReporteInscripciones(ReporteFiltroDto filtro) {
        return ejecutar(() -> agregacion.inscripciones(filtro,eventosFiltrados(filtro,null)));
    }

    @Override
    public ReporteAsistenciaResumenDto generarReporteAsistencia(ReporteFiltroDto filtro) {
        return ejecutar(() -> agregacion.asistencia(filtro,eventosFiltrados(filtro,null)));
    }

    @Override
    public ReporteCategoriasDto generarReporteCategorias(ReporteFiltroDto filtro) {
        return ejecutar(() -> agregacion.categorias(filtro,eventosFiltrados(filtro,null)));
    }

    @Override
    public ReporteEspaciosDto generarReporteEspacios(ReporteFiltroDto filtro) {
        return ejecutar(() -> agregacion.espacios(filtro,eventosFiltrados(filtro,null)));
    }

    @Override
    public ReporteParticipacionEstudianteDto generarParticipacionEstudiante(Long estudianteId, ReporteFiltroDto filtro) {
        return ejecutar(() -> agregacion.participacion(estudianteId,filtro,eventosFiltrados(filtro,estudianteId)));
    }

    private List<EventoClientDto> eventosFiltrados(ReporteFiltroDto filtro, Long estudianteConsulta) {
        List<EventoClientDto> eventos = eventoClient.listar();
        if (eventos == null || eventos.stream().anyMatch(e -> e == null || e.id() == null || e.organizadorId() == null
                || e.categoriaId() == null || e.cupoMaximo() == null || e.cupoMaximo() < 0 || e.estado() == null))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Eventos devolvio datos incompletos");
        return eventos.stream().filter(e -> puedeIncluirEvento(e.organizadorId(),estudianteConsulta))
                .filter(e -> filtro.getEventoId()==null || filtro.getEventoId().equals(e.id()))
                .filter(e -> filtro.getCategoriaId()==null || filtro.getCategoriaId().equals(e.categoriaId()))
                .filter(e -> filtro.getEstadoEvento()==null || filtro.getEstadoEvento().equals(e.estado())).toList();
    }

    private <T> T ejecutar(Supplier<T> operacion) {
        try { return operacion.get(); }
        catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Falta una referencia requerida para completar el reporte",ex);
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No fue posible completar la agregacion de proveedores",ex);
        }
    }

    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            EventoClientDto evento = eventoClient.obtener(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeConsultarAsistenciaEvento(Long eventoId) {
        return Identidad.administrador() || Identidad.docente() || puedeGestionarEvento(eventoId);
    }

    public boolean puedeConsultarParticipacion(Long estudianteId, Long eventoId) {
        if (Identidad.administrador() || Identidad.docente() || Identidad.usuarioId().equals(estudianteId)) { return true; }
        if (!puedeGestionarEvento(eventoId) || estudianteId == null) { return false; }
        try {
            List<InscripcionClientDto> filas = inscripcionClient.listar(eventoId, estudianteId, null, null, null, null);
            return filas != null && !filas.isEmpty();
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar la participacion");
        }
    }

    private boolean puedeIncluirEvento(Long organizadorId, Long estudianteConsulta) {
        return Identidad.administrador() || Identidad.docente()
                || estudianteConsulta != null && Identidad.usuarioId().equals(estudianteConsulta)
                || Identidad.organizador() && Identidad.usuarioId().equals(organizadorId);
    }

}
