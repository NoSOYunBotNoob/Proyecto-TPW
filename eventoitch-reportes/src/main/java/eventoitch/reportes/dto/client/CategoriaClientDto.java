package eventoitch.reportes.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CategoriaClientDto(
		Long id,
		String nombre,
		String descripcion,
		String colorIdentificador,
		Boolean estatus) {
}
