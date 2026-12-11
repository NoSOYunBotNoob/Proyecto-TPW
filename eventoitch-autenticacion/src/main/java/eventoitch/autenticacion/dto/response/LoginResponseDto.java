package eventoitch.autenticacion.dto.response;

import java.time.ZonedDateTime;
import java.util.List;

public record LoginResponseDto(
		String token,
		String tipo,
		ZonedDateTime emitidoEn,
		ZonedDateTime expiraEn,
		String duracion,
		long duracionSegundos,
		String zonaHoraria,
		Long usuarioId,
		String tipoUsuario,
		boolean aprobada,
		List<String> roles) {
}
