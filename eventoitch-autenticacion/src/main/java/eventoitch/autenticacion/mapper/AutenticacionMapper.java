package eventoitch.autenticacion.mapper;

import java.util.stream.Collectors;

import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;
import eventoitch.autenticacion.entity.Autenticacion;

public class AutenticacionMapper {
	
	public static AutenticacionResponseDto mapToAutenticacionResponseDto(
			Autenticacion autenticacion) {
		return new AutenticacionResponseDto(
				autenticacion.getId(),
				autenticacion.getUsuarioId(),
				autenticacion.getUsername(),
				autenticacion.getUltimoAcceso(),
				autenticacion.getAutenticacionRoles().stream()
						.filter((autenticacionRol) -> autenticacionRol.getRol().getActivo())
						.map((autenticacionRol) -> autenticacionRol.getRol().getNombre())
						.collect(Collectors.toList())
				);
	}
	
}
