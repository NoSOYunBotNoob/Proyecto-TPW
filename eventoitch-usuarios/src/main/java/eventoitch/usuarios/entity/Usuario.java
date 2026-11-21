package eventoitch.usuarios.entity;

import eventoitch.usuarios.enums.CategoriaUsuario;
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
	@Column(nullable = false)
	private String nombre;
	@Column(nullable = false)
	private String apellidos;
	@Column(nullable = false, unique = true)
	private String email;
	private String telefono;
	@Column(length = 255)
	private String fotografia;
	@Column(nullable = false)
	private Boolean estatus = true;
	@Enumerated(EnumType.STRING)
	@Column(name = "categoria_usuario", nullable = false)
	private CategoriaUsuario categoriaUsuario;
	
}
