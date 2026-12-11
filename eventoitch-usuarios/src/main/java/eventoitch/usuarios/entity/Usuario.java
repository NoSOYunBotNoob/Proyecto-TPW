package eventoitch.usuarios.entity;


import eventoitch.usuarios.enums.TipoUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "usuario_id")
	private Long usuarioId;

	@Column(nullable = false, length = 100)
	private String nombre;

	@Column(nullable = false, length = 150)
	private String apellidos;

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(length = 10)
	private String telefono;

	@Column(name = "url_fotografia", length = 255)
	private String urlFotografia;

	
	@Column(nullable = false)
	private Boolean estatus = true;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_usuario", nullable = false, length = 32)
	private TipoUsuario tipoUsuario;
}
