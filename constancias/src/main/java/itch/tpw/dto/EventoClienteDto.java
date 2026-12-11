package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown=true)
public class EventoClienteDto {
    private Long id;
    private String titulo;
    private String descripcion;
    @com.fasterxml.jackson.annotation.JsonAlias("categoriaId") private Long idCategoria;
    @com.fasterxml.jackson.annotation.JsonAlias("espacioId") private Long idEspacio;
    @com.fasterxml.jackson.annotation.JsonAlias("organizadorId") private Long idOrganizador;
    private Integer cupoMaximo;
    private Boolean esAlAireLibre;
    private String estado;
    private String fecha;
    private String horaInicio;
    private String horaFin;
    private Boolean estatus;
}
