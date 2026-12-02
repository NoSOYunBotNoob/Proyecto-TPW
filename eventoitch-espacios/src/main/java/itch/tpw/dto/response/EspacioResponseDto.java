
package itch.tpw.dto.response;

import itch.tpw.enums.EstadoEspacio;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class EspacioResponseDto {

    private Long id;
    private String nombre;
    private String fotoLugar;
    private Long tipoId;
    private String tipo;
    private Integer capacidad;
    private Boolean esAlAireLibre;
    private String ubicacionFisica;
    private EstadoEspacio estado;
    private Boolean estatus;
}
