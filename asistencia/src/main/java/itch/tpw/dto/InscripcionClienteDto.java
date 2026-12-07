package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InscripcionClienteDto {
    private Long id;
    private Long idEvento;
    private Long idEstudiante;
    private String fechaInscripcion;
    private String estado;
    private Integer estatus;
    private Long agendaId;
}
