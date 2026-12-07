package eventoitch.usuarios.service;

import java.util.List;

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;

public interface UsuarioService {

	UsuarioResponseDto crearUsuario(UsuarioRequestDto dto);

    UsuarioResponseDto crearUsuario(UsuarioRequestDto dto, org.springframework.web.multipart.MultipartFile foto);

	List<UsuarioResponseDto> listarTodosUsuarios();

	UsuarioResponseDto buscarUsuarioPorId(Long usuarioId);

	UsuarioResponseDto buscarAdministradorBase();

	List<UsuarioResponseDto> buscarPorNombre(String nombre);

	List<UsuarioResponseDto> buscarPorEmail(String email);

	List<UsuarioResponseDto> buscarPorTelefono(String telefono);

	List<UsuarioResponseDto> listarPorEstatus(Boolean estatus);

	List<UsuarioResponseDto> listarOrganizadoresActivos();

	UsuarioResponseDto buscarOrganizadorActivoPorId(Long usuarioId);

	UsuarioResponseDto convertirEnOrganizador(Long usuarioId);

	UsuarioResponseDto modificarUsuario(Long usuarioId, UsuarioRequestDto dto);

	void eliminarUsuario(Long usuarioId);
}
