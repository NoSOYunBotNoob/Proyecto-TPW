package eventoitch.usuarios.service;
import eventoitch.usuarios.security.Identidad;

import java.util.List;

import eventoitch.usuarios.dto.request.RegistroUsuarioInternoRequestDto;
import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.RegistroUsuarioInternoResponseDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;

public interface UsuarioService {

	UsuarioResponseDto crearUsuario(UsuarioRequestDto dto);

    UsuarioResponseDto crearUsuario(UsuarioRequestDto dto, org.springframework.web.multipart.MultipartFile foto);

	void validarDisponibilidadRegistro(RegistroUsuarioInternoRequestDto dto);

	RegistroUsuarioInternoResponseDto registrarPersonaPublica(RegistroUsuarioInternoRequestDto dto);

	void revertirRegistroPublico(Long usuarioId);

	List<UsuarioResponseDto> listarTodosUsuarios();

	UsuarioResponseDto buscarUsuarioPorId(Long usuarioId);

	UsuarioResponseDto buscarAdministradorBase();

    UsuarioResponseDto inicializarAdministradorBase();

	List<UsuarioResponseDto> buscarPorNombre(String nombre);

	List<UsuarioResponseDto> buscarPorEmail(String email);

	List<UsuarioResponseDto> buscarPorTelefono(String telefono);

	List<UsuarioResponseDto> listarPorEstatus(Boolean estatus);

	List<UsuarioResponseDto> listarOrganizadoresActivos();

	UsuarioResponseDto buscarOrganizadorActivoPorId(Long usuarioId);

	UsuarioResponseDto convertirEnOrganizador(Long usuarioId);

	UsuarioResponseDto modificarUsuario(Long usuarioId, UsuarioRequestDto dto);

	void eliminarUsuario(Long usuarioId);

    boolean puedeAccederPerfil(Long usuarioId);
}
