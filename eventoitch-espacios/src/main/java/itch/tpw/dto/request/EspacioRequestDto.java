
package itch.tpw.dto.request;

import itch.tpw.enums.EstadoEspacio;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class EspacioRequestDto {

    private String nombre;
    private Long tipoId;
    private Integer capacidad;
    private Boolean esAlAireLibre;
    private String ubicacionFisica;
    private EstadoEspacio estado;
}
