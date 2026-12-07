package eventoitch.usuarios.service;

import java.util.List;

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;

public interface DocenteService {

	DocenteResponseDto crearDocente(DocenteRequestDto dto);

	List<DocenteResponseDto> listarTodosDocentes();

	DocenteResponseDto buscarDocentePorId(Long usuarioId);

	List<DocenteResponseDto> listarPorEstatus(Boolean estatus);

	DocenteResponseDto modificarDocente(Long usuarioId, DocenteRequestDto dto);

	void eliminarDocente(Long usuarioId);
}
