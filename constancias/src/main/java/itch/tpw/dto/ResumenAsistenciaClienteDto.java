package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown=true)
public class ResumenAsistenciaClienteDto {
    private Long idEvento;
    private Long idEstudiante;
    private Integer totalDias;
    private Integer diasAsistidos;
    private Double porcentaje;
    private Boolean cumple;
    private String huella;
}
