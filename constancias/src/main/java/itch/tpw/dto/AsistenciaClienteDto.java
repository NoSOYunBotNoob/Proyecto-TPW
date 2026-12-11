package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AsistenciaClienteDto {
    private Long id;
    private Long idInscripcion;
    private Long idEvento;
    private Long idEstudiante;
    private String fechaHoraEntrada;
    private String metodoValidacion;
    private Boolean asistio;
    private Integer estatus;
}
