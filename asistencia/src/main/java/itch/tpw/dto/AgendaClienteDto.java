package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AgendaClienteDto {
    private Long id;
    private Long idEvento;
    private Long idEspacio;
    private String fechaInicio;
    private String fechaFin;
    private Integer totalDias;
    private String horaInicio;
    private String horaFin;
    private String estadoDisponibilidad;
    private Integer estatus;
}
