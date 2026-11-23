package eventoitch.reportes.dto.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EspacioClientDto(
		Long id,
		String nombre,
		String fotoLugar,
		Long tipoId,
		String tipo,
		Integer capacidad,
		Boolean esAlAireLibre,
		String ubicacionFisica,
		String estado,
		Boolean estatus) {
}
