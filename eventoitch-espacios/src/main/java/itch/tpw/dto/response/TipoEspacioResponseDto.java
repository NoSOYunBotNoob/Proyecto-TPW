
package itch.tpw.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class TipoEspacioResponseDto {

    private Long id;
    private String nombre;
    private String descripcion;
    private Boolean estatus;
}
