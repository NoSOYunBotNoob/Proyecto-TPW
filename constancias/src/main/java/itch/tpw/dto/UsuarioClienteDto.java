package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioClienteDto {
    private Long id;
    private String nombre;
    private String apellidos;
    private String numeroControlRfc;
    private String email;
    private String telefono;
    private String fotografia;
    private String tipoUsuario;
    private Integer estado;
}
