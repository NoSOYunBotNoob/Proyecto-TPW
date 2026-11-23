package eventoitch.reportes.dto.response;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ReporteAsistenciaDto {

	private Long eventoId;
	private String tituloEvento;
	private List<AsistenciaReporteDto> asistencias = new ArrayList<>();

}
