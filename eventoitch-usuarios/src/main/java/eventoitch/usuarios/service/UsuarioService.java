package eventoitch.usuarios.service;

import java.util.List;

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;

public interface UsuarioService {
	
	//Crear usuario
	UsuarioRequestDto crearUsuario (UsuarioRequestDto dto);
	
	//Listar/Buscar usuarios
	List<UsuarioResponseDto> listarTodosUsuarios();
	
	UsuarioResponseDto buscarUsuarioPorId(Long usuarioId);

	UsuarioResponseDto buscarAdministradorBase();
	
	List<UsuarioResponseDto> buscarPorNombre(String nombre);
	
	List<UsuarioResponseDto> buscarPorEmail(String email);
	
	List<UsuarioResponseDto> buscarPorTelefono(String telefono);
	
	//Listar por estatus
	List<UsuarioResponseDto> listarPorEstatus(Boolean estatus);
	
	//Modificar usuario
	UsuarioRequestDto modificarUsuario(Long usuarioId, UsuarioRequestDto dto);
	
	//Eliminar usuario
	void eliminarUsuario(Long usuarioId);
	
}
