package eventoitch.usuarios.mapper;

import eventoitch.usuarios.dto.request.EstudianteRequestDto;
import eventoitch.usuarios.dto.response.EstudianteResponseDto;
import eventoitch.usuarios.entity.Estudiante;

public class EstudianteMapper {

	public static Estudiante mapToEstudiante(EstudianteRequestDto dto) {
		return new Estudiante(
				null,
				UsuarioMapper.mapToUsuario(dto.getUsuario()),
				dto.getNumeroControl()
				);
	}

	public static EstudianteResponseDto mapToEstudianteResponseDto(Estudiante estudiante) {
		return new EstudianteResponseDto(
				estudiante.getNumeroControl(),
				UsuarioMapper.mapToUsuarioResponseDto(estudiante.getUsuario())
				);
	}
}
