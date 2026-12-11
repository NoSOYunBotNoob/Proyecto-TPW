package eventoitch.autenticacion.dto.response;

import java.util.List;

/** Estado actual para decisiones de dominio; no contiene credenciales ni sesiones. */
public record EstadoCuentaInternaDto(Long usuarioId, boolean aprobada, List<String> roles) {}
