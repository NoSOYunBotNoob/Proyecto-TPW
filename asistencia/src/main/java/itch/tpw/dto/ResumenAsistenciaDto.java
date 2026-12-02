package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResumenAsistenciaDto {
    private Long idEvento;
    private Long idEstudiante;
    private Integer totalDias;
    private Integer diasAsistidos;
    private Double porcentaje;
    // true solo si porcentaje == 100
    private Boolean cumple;
    private Integer totalSesiones;
    private Integer sesionesAsistidas;
    private Integer registrosPorRevisar;
    private String huella;

    public ResumenAsistenciaDto(Long idEvento,Long idEstudiante,Integer totalDias,Integer diasAsistidos,
            Double porcentaje,Boolean cumple) {
        this.idEvento=idEvento;
        this.idEstudiante=idEstudiante;
        this.totalDias=totalDias;
        this.diasAsistidos=diasAsistidos;
        this.porcentaje=porcentaje;
        this.cumple=cumple;
        this.totalSesiones=totalDias;
        this.sesionesAsistidas=diasAsistidos;
        this.registrosPorRevisar=0;
    }
}
