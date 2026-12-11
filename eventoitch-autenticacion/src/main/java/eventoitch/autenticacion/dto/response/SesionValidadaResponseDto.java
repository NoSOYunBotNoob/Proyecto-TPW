package eventoitch.autenticacion.dto.response;

import java.time.Instant;
import java.util.List;

public record SesionValidadaResponseDto(String jti, Long usuarioId, String username,
        boolean aprobada, boolean organizadorAprobado, List<String> roles, Instant expiraEn) {}
