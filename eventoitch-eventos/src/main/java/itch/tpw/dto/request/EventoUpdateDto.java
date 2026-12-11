
package itch.tpw.dto.request;

import itch.tpw.enums.EstadoEvento;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class EventoUpdateDto {

    private String titulo;
    private String descripcion;
    private Long categoriaId;
    private Long espacioId;
    private Long organizadorId;
    private Integer cupoMaximo;
    private Boolean esAlAireLibre;
    private EstadoEvento estado;
}
