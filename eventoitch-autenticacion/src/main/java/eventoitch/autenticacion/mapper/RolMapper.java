package eventoitch.autenticacion.mapper;

import java.util.ArrayList;

import eventoitch.autenticacion.dto.request.RolRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;
import eventoitch.autenticacion.entity.Rol;

public class RolMapper {
	
	public static Rol mapToRol(RolRequestDto dto) {
		return new Rol(
				null,
				dto.getNombre(),
				dto.getDescripcion(),
				dto.getActivo(),
				new ArrayList<>()
				);
	}
	
	public static RolResponseDto mapToRolResponseDto(Rol rol) {
		return new RolResponseDto(
				rol.getId(),
				rol.getNombre(),
				rol.getDescripcion(),
				rol.getActivo()
				);
	}
	
}
