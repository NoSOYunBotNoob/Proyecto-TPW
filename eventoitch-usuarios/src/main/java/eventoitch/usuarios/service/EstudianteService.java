package eventoitch.usuarios.service;

import java.util.List;

import eventoitch.usuarios.dto.request.EstudianteRequestDto;
import eventoitch.usuarios.dto.response.EstudianteResponseDto;

public interface EstudianteService {

	EstudianteResponseDto crearEstudiante(EstudianteRequestDto dto);

	List<EstudianteResponseDto> listarTodosEstudiantes();

	EstudianteResponseDto buscarEstudiantePorId(Long usuarioId);

	List<EstudianteResponseDto> listarPorEstatus(Boolean estatus);

	EstudianteResponseDto modificarEstudiante(Long usuarioId, EstudianteRequestDto dto);

	void eliminarEstudiante(Long usuarioId);
}
