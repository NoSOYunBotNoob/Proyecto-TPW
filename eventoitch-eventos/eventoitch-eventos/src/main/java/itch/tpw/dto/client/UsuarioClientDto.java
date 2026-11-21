
package itch.tpw.dto.client;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown=true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioClientDto {

    private Long usuarioId;
    private String nombre;
    private String apellidos;
    private String email;
    private String telefono;
    private Boolean estatus;
    private String categoriaUsuario;
}


