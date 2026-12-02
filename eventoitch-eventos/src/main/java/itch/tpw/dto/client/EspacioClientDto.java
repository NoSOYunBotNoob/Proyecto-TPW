
package itch.tpw.dto.client;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EspacioClientDto {

    private Long id;
    private String nombre;
    private Integer capacidad;
    private Boolean esAlAireLibre;
    private String estado;
    private Boolean estatus;
    
    private String ubicacionFisica;
    private String fotoLugar;
}
