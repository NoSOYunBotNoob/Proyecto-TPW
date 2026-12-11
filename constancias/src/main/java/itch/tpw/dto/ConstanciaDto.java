package itch.tpw.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConstanciaDto {
    private Long id;
    private Long idEstudiante;
    private Long idEvento;
    private String folioUnico;
    private LocalDateTime fechaEmision;
    private String urlDocumentoPdf;
    private String plantillaUsada;
    private String nombreEstudiante;
    private String tituloEvento;
    private Integer estatus;
}
