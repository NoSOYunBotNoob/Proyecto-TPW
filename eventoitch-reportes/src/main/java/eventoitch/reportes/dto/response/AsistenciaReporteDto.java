package eventoitch.reportes.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AsistenciaReporteDto {

	private Long asistenciaId;
	private String nombreEstudiante;
	private String estadoInscripcion;
	private LocalDateTime fechaInscripcion;
	private LocalDate fechaAsistencia;
	private LocalDateTime fechaHoraEntrada;
	private Boolean asistio;
	private String metodoValidacion;
	private Integer estatus;
	private Long sesionId;
	private String tipoParticipante;

}
