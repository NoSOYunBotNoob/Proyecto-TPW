package eventoitch.usuarios.mapper;

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.entity.Usuario;

public class UsuarioMapper {
	
	public static UsuarioRequestDto mapToUsuarioRequestDto(Usuario usuario) {
		return new UsuarioRequestDto(
				usuario.getUsuarioId(),
				usuario.getNombre(),
				usuario.getApellidos(),
				usuario.getEmail(),
				usuario.getTelefono(),
				usuario.getFotografia(),
				usuario.getEstatus(),
				usuario.getCategoriaUsuario()
				);
	}
	
	public static Usuario mapToUsuario(UsuarioRequestDto dto) {
		return new Usuario(
				null,
				dto.getNombre(),
				dto.getApellidos(),
				dto.getEmail(),
				dto.getTelefono(),
				dto.getFotografia(),
				dto.getEstatus(),
				dto.getCategoriaUsuario()
				);
	}
	
	public static UsuarioResponseDto mapToUsuarioResponseDto(Usuario usuario) {
		return new UsuarioResponseDto(
				usuario.getUsuarioId(),
				usuario.getNombre(),
				usuario.getApellidos(),
				usuario.getEmail(),
				usuario.getTelefono(),
				usuario.getEstatus(),
				usuario.getCategoriaUsuario().toString()
				);
	}
	
	

}
