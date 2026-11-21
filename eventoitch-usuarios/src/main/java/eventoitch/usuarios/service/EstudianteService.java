package eventoitch.usuarios.service;

import java.util.List;

import eventoitch.usuarios.dto.request.EstudianteRequestDto;
import eventoitch.usuarios.dto.response.EstudianteResponseDto;

public interface EstudianteService {
	
	//Crear estudiante
	EstudianteRequestDto crearEstudiante (EstudianteRequestDto dto);
	
	//Listar/Buscar estudiantes
	List<EstudianteResponseDto> listarTodosEstudiantes();
	
	EstudianteResponseDto buscarEstudiantePorId(Long usuarioId);
	//Listar por estatus
	List<EstudianteResponseDto> listarPorEstatus(Boolean estatus);
	
	//Modificar estudiante
	EstudianteRequestDto modificarEstudiante(Long usuarioId, EstudianteRequestDto dto);
	
	//Eliminar estudiante
	void eliminarEstudiante(Long usuarioId);
	
}
