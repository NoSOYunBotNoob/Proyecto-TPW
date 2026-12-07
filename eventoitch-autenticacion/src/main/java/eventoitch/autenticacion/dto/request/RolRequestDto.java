package eventoitch.autenticacion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class RolRequestDto {
	//id se genera automaticamente
	@Positive(message = "El id del rol no es valido")
	private Long id;
	@NotBlank(message = "El nombre del rol es obligatorio")
	@Size(max = 100, message = "El nombre del rol no puede exceder 100 caracteres")
	private String nombre;
	@Size(max = 255, message = "La descripcion no puede exceder 255 caracteres")
	private String descripcion;
	@NotNull(message = "El estado del rol es obligatorio")
	private Boolean activo;
	
}
