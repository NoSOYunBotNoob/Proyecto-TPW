package itch.tpw.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class CategoriaRequestDto {

	private String nombre;
	private String descripcion;
	private String colorIdentificador;
}
