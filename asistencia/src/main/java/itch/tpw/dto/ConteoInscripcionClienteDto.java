package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConteoInscripcionClienteDto {
    private Long idEvento;
    private Long inscritos;
    private Long listaEspera;
    private Long cancelados;
}
