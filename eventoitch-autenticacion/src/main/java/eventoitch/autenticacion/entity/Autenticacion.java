package eventoitch.autenticacion.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
public class Autenticacion {
    @jakarta.persistence.Version
    @Column(nullable=false, columnDefinition="bigint default 0")
    private Long version = 0L;
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(name = "usuario_id", nullable = false, unique = true)
	private Long usuarioId;
	@Column(nullable = false, unique = true)
	private String username;
	@Column(name = "password_hash", nullable = false)
	private String passwordHash;
	@Column(name = "ultimo_acceso")
	private LocalDateTime ultimoAcceso;
	@Column(nullable=false, columnDefinition="boolean default true")
	private Boolean aprobada = true;
	@OneToMany(mappedBy = "autenticacion", cascade = CascadeType.ALL,
			orphanRemoval = true)
	private List<AutenticacionRol> autenticacionRoles = new ArrayList<>();
	
}
