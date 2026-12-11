package itch.tpw.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class CategoriaResponseDto {

	private Long id;
	private String nombre;
	private String descripcion;
	private String colorIdentificador;
	private Boolean estatus;
}
