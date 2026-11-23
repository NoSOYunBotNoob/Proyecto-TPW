package eventoitch.reportes.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReporteFiltroDto {

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate fechaInicio;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate fechaFin;

	@Positive(message = "eventoId debe ser positivo")
	private Long eventoId;

	@Positive(message = "categoriaId debe ser positivo")
	private Long categoriaId;

	@Positive(message = "espacioId debe ser positivo")
	private Long espacioId;

	@Pattern(
			regexp = "PROGRAMADO|EN_RIESGO|MANTENIDO|REPROGRAMADO|CAMBIO_UBICACION|CANCELADO|FINALIZADO",
			message = "estadoEvento no es valido")
	private String estadoEvento;

	@Pattern(
			regexp = "CANCELADO|EN_LISTA_ESPERA|INSCRITO",
			message = "estadoInscripcion no es valido")
	private String estadoInscripcion;

	@AssertTrue(message = "fechaInicio no puede ser posterior a fechaFin")
	public boolean isRangoFechasValido() {
		return fechaInicio == null || fechaFin == null
				|| !fechaInicio.isAfter(fechaFin);
	}
}
