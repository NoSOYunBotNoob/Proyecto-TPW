package eventoitch.autenticacion.service;

import java.util.List;

import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.dto.request.CredencialesRequestDto;
import eventoitch.autenticacion.dto.request.LoginRequestDto;
import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;
import eventoitch.autenticacion.dto.response.LoginResponseDto;

public interface AutenticacionService {
	
	//Crear autenticacion
	AutenticacionResponseDto crearAutenticacion(AutenticacionRequestDto dto);
	
	//Listar/Buscar autenticaciones
	List<AutenticacionResponseDto> listarTodasAutenticaciones();
	
	AutenticacionResponseDto buscarAutenticacionPorId(Long id);

	AutenticacionResponseDto buscarMiAutenticacion(Long usuarioId);
	
	//Modificar autenticacion
	AutenticacionResponseDto modificarAutenticacion(Long id, AutenticacionRequestDto dto);

	AutenticacionResponseDto modificarMiAutenticacion(
			Long usuarioId, CredencialesRequestDto dto);
	
	//Eliminar autenticacion
	void eliminarAutenticacion(Long id);
	
	//Iniciar sesion
	LoginResponseDto iniciarSesion(LoginRequestDto dto);
	
	//Asignar/Eliminar roles
	AutenticacionResponseDto asignarRol(Long autenticacionId, Long rolId);
	
	AutenticacionResponseDto eliminarRol(Long autenticacionId, Long rolId);
	
}
