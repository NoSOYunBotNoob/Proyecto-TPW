package eventoitch.autenticacion.service;

import java.util.List;

import eventoitch.autenticacion.dto.request.RolRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;

public interface RolService {
	
	//Crear rol
	RolResponseDto crearRol(RolRequestDto dto);
	
	//Listar/Buscar roles
	List<RolResponseDto> listarTodosRoles();
	
	RolResponseDto buscarRolPorId(Long id);
	
	List<RolResponseDto> listarPorActivo(Boolean activo);
	
	//Modificar rol
	RolResponseDto modificarRol(Long id, RolRequestDto dto);
	
	//Eliminar rol
	void eliminarRol(Long id);
	
}
