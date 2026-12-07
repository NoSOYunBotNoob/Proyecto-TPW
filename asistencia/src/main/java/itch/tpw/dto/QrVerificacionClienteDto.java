package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class QrVerificacionClienteDto {
    private Boolean valido;
    private String motivo;
    private Long idInscripcion;
}
