package eventoitch.autenticacion.entity;

import java.time.Instant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sesiones_usuario", indexes = @Index(name = "idx_sesion_usuario", columnList = "usuario_id"))
@Getter
@Setter
public class SesionUsuario {
	@Id
	@Column(length = 36)
	private String jti;
	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;
	@Column(name = "expira_en", nullable = false)
	private Instant expiraEn;
	@Column(nullable = false)
	private boolean revocada;
}
