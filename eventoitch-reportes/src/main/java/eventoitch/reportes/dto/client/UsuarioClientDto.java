package eventoitch.reportes.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsuarioClientDto(
		Long usuarioId,
		String nombre,
		String apellidos,
		String email,
		String telefono,
		Boolean estatus,
		String categoriaUsuario) {
	public String nombreCompleto() {
		String valor = ((nombre == null ? "" : nombre) + " "
				+ (apellidos == null ? "" : apellidos)).trim();
		return valor.isBlank() ? "No disponible" : valor;
	}
}
