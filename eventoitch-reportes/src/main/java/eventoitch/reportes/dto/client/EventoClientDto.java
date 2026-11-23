package eventoitch.reportes.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EventoClientDto(
		Long id,
		String titulo,
		String descripcion,
		Long categoriaId,
		Long espacioId,
		Long organizadorId,
		Integer cupoMaximo,
		Boolean esAlAireLibre,
		String estado,
		Boolean estatus) {
}
