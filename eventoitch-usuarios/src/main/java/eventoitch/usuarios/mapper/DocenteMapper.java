package eventoitch.usuarios.mapper;

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;
import eventoitch.usuarios.entity.Docente;

public class DocenteMapper {
	
	public static DocenteRequestDto mapToDocenteRequestDto(Docente docente) {
		return new DocenteRequestDto(
				docente.getRfc(),
				UsuarioMapper.mapToUsuarioRequestDto(docente.getUsuario())
				);
	}
	
	public static Docente mapToDocente(DocenteRequestDto dto) {
		return new Docente(
				null,
				UsuarioMapper.mapToUsuario(dto.getUsuario()),
				dto.getRfc()
				);
	}
	
	public static DocenteResponseDto mapToDocenteResponseDto(Docente docente) {
		return new DocenteResponseDto(
				docente.getRfc(),
				UsuarioMapper.mapToUsuarioResponseDto(docente.getUsuario())
				);
	}
	
}
