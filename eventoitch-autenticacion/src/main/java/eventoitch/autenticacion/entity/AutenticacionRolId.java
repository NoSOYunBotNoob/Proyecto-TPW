package eventoitch.autenticacion.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class AutenticacionRolId implements Serializable {
	
	private static final long serialVersionUID = 1L;
	
	@Column(name = "autenticacion_id")
	private Long autenticacionId;
	@Column(name = "rol_id")
	private Long rolId;
	
}
