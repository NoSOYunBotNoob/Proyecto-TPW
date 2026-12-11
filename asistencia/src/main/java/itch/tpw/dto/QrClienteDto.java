package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class QrClienteDto {
    private Long id;
    private Long idInscripcion;
    private String codigoHash;
    private String qrImagenBase64;
    private String fechaGeneracion;
    private String fechaExpiracion;
    private Boolean fueUsado;
    private Integer estatus;
}
