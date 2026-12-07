package eventoitch.autenticacion.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
public class AutenticacionRol {
	@EmbeddedId
	private AutenticacionRolId id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("autenticacionId")
	@JoinColumn(name = "autenticacion_id", nullable = false)
	private Autenticacion autenticacion;
	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@MapsId("rolId")
	@JoinColumn(name = "rol_id", nullable = false)
	private Rol rol;
	
}
