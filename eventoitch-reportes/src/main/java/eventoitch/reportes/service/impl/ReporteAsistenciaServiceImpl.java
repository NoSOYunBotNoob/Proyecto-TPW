package eventoitch.reportes.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.reportes.client.AsistenciaClient;
import eventoitch.reportes.client.EventoClient;
import eventoitch.reportes.client.InscripcionClient;
import eventoitch.reportes.client.UsuarioClient;
import eventoitch.reportes.dto.client.AsistenciaClientDto;
import eventoitch.reportes.dto.client.EventoClientDto;
import eventoitch.reportes.dto.client.InscripcionClientDto;
import eventoitch.reportes.dto.client.UsuarioClientDto;
import eventoitch.reportes.dto.response.AsistenciaReporteDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaDto;
import eventoitch.reportes.service.ReporteAsistenciaService;
import eventoitch.reportes.service.ReportePdfService;
import feign.FeignException;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class ReporteAsistenciaServiceImpl implements ReporteAsistenciaService {

	private AsistenciaClient asistenciaClient;
	private UsuarioClient usuarioClient;
	private EventoClient eventoClient;
	private InscripcionClient inscripcionClient;
	private ReportePdfService reportePdfService;

	@Override
	public byte[] generarReportePorEvento(Long idEvento) {
		if (idEvento == null || idEvento <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El id del evento debe ser positivo");
		}
		try {
			EventoClientDto evento = eventoClient.obtener(idEvento);
			List<AsistenciaClientDto> asistencias = asistenciaClient
					.listarPorEvento(idEvento);
            if (evento == null || !idEvento.equals(evento.id()) || asistencias == null
                    || asistencias.stream().anyMatch(a -> a == null || a.id() == null || !idEvento.equals(a.idEvento())
                            || a.idEstudiante() == null || a.idInscripcion() == null || a.fechaAsistencia() == null))
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Datos incompletos para el registro de asistencias");
			Map<Long, UsuarioClientDto> usuarios = new HashMap<>();
			Map<Long, InscripcionClientDto> inscripciones = new HashMap<>();
			List<AsistenciaReporteDto> filas = asistencias.stream()
					.map(asistencia -> mapToAsistenciaReporteDto(
							asistencia, usuarios, inscripciones))
					.collect(Collectors.toList());
			ReporteAsistenciaDto reporte = new ReporteAsistenciaDto(
					idEvento,
					evento.titulo(),
					filas);
			return reportePdfService.generarReporteAsistencias(reporte);
		} catch (FeignException.NotFound exception) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"El evento o uno de sus datos relacionados no existe", exception);
		} catch (FeignException exception) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE,
					"No fue posible consultar los microservicios para generar el reporte",
					exception);
		}
	}

	private AsistenciaReporteDto mapToAsistenciaReporteDto(
			AsistenciaClientDto asistencia,
			Map<Long, UsuarioClientDto> usuarios,
			Map<Long, InscripcionClientDto> inscripciones) {
		UsuarioClientDto usuario = buscarUsuario(asistencia.idEstudiante(), usuarios);
		InscripcionClientDto inscripcion = buscarInscripcion(
				asistencia.idInscripcion(), asistencia.idEstudiante(),
				asistencia.idEvento(), inscripciones);
		return new AsistenciaReporteDto(
				asistencia.id(),
				nombreCompleto(usuario),
				inscripcion == null || inscripcion.estado() == null
						? "No disponible" : inscripcion.estado(),
				inscripcion == null ? null : inscripcion.fechaInscripcion(),
				asistencia.fechaAsistencia(),
				asistencia.fechaHoraEntrada(),
				asistencia.asistio(),
				asistencia.metodoValidacion() == null
						? "No disponible" : asistencia.metodoValidacion(),
				asistencia.estatus(), asistencia.sesionId(), usuario.tipoUsuario());
	}

	private UsuarioClientDto buscarUsuario(Long idEstudiante,
			Map<Long, UsuarioClientDto> usuarios) {
        if (idEstudiante == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Participante sin identificador");
        UsuarioClientDto usuario = usuarios.computeIfAbsent(idEstudiante, usuarioClient::obtenerInterno);
        if (usuario == null || !idEstudiante.equals(usuario.usuarioId()) || usuario.tipoUsuario() == null)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Perfil de participante incompleto");
        return usuario;
	}

	private InscripcionClientDto buscarInscripcion(Long idInscripcion,
			Long idEstudiante, Long idEvento,
			Map<Long, InscripcionClientDto> inscripciones) {
        if (idInscripcion == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Asistencia sin referencia de inscripcion");
		InscripcionClientDto inscripcion = inscripciones.computeIfAbsent(
				idInscripcion, inscripcionClient::obtener);
		if (inscripcion == null
				|| idEstudiante == null
				|| idEvento == null
				|| !idEstudiante.equals(inscripcion.estudianteId())
				|| !idEvento.equals(inscripcion.eventoId())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Referencia de inscripcion incompatible con la asistencia");
		}
		return inscripcion;
	}

	private String nombreCompleto(UsuarioClientDto usuario) {
		if (usuario == null) {
			return "No disponible";
		}
		return usuario.nombreCompleto();
	}

}
