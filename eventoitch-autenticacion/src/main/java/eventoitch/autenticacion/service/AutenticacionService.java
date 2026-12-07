package eventoitch.autenticacion.service;

import java.util.List;

import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;

public interface AutenticacionService {

    eventoitch.autenticacion.dto.response.LoginResponseDto iniciarSesion(
        eventoitch.autenticacion.dto.request.LoginRequestDto dto);
    AutenticacionResponseDto buscarMiAutenticacion(Long usuarioId);
    AutenticacionResponseDto modificarMiAutenticacion(Long usuarioId,
        eventoitch.autenticacion.dto.request.CredencialesRequestDto dto);
    AutenticacionResponseDto aprobar(Long id, boolean aprobada);
	
	//Crear autenticacion
	AutenticacionResponseDto crearAutenticacion(AutenticacionRequestDto dto);
	
	//Listar/Buscar autenticaciones
	List<AutenticacionResponseDto> listarTodasAutenticaciones();
	
	AutenticacionResponseDto buscarAutenticacionPorId(Long id);
	
	//Modificar autenticacion
	AutenticacionResponseDto modificarAutenticacion(Long id, AutenticacionRequestDto dto);
	
	//Eliminar autenticacion
	void eliminarAutenticacion(Long id);

	//Asignar/Eliminar roles
	AutenticacionResponseDto asignarRol(Long autenticacionId, Long rolId);
	
	AutenticacionResponseDto eliminarRol(Long autenticacionId, Long rolId);
	
}
