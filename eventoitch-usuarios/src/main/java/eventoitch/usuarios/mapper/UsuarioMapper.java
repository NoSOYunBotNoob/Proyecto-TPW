package eventoitch.usuarios.mapper;

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.entity.Usuario;

public class UsuarioMapper {

	public static Usuario mapToUsuario(UsuarioRequestDto dto) {
		Usuario usuario = new Usuario();
		usuario.setNombre(dto.getNombre());
		usuario.setApellidos(dto.getApellidos());
		usuario.setEmail(dto.getEmail());
		usuario.setTelefono(dto.getTelefono());
		return usuario;
	}

	public static UsuarioResponseDto mapToUsuarioResponseDto(Usuario usuario) {
		return new UsuarioResponseDto(
				usuario.getUsuarioId(),
				usuario.getNombre(),
				usuario.getApellidos(),
				usuario.getEmail(),
				usuario.getTelefono(),
				urlFoto(usuario),
				usuario.getEstatus(),
				usuario.getTipoUsuario().name()
				);
	}

    private static String urlFoto(Usuario usuario) {
        String referencia=usuario.getUrlFotografia();
        if (referencia==null || !referencia.matches("[a-f0-9-]{36}\\.(png|jpg|gif)")) return null;
        return "/api/usuarios/" + usuario.getUsuarioId() + "/foto";
    }
}
