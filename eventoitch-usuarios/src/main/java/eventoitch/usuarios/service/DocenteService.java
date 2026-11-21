package eventoitch.usuarios.service;

import java.util.List;

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;

public interface DocenteService {
	
	//Crear docente
	DocenteRequestDto crearDocente (DocenteRequestDto dto);
	
	//Listar/Buscar docentes
	List<DocenteResponseDto> listarTodosDocentes();
	
	DocenteResponseDto buscarDocentePorId(Long usuarioId);
	//Listar por estatus
	List<DocenteResponseDto> listarPorEstatus(Boolean estatus);
	
	//Modificar docente
	DocenteRequestDto modificarDocente(Long usuarioId, DocenteRequestDto dto);
	
	//Eliminar docente
	void eliminarDocente(Long usuarioId);
	
}
