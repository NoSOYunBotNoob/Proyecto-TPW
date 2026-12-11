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
    // null identifica una entidad nueva; JPA asigna la version al persistir.
    private Long version;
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
	@Column(nullable=false, columnDefinition="boolean default false")
	private Boolean aprobada = false;
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(name = "solicitud_organizador", nullable = false, columnDefinition = "varchar(30) default 'SIN_SOLICITUD'")
    private EstadoSolicitudOrganizador solicitudOrganizador = EstadoSolicitudOrganizador.SIN_SOLICITUD;
	@OneToMany(mappedBy = "autenticacion", cascade = CascadeType.ALL,
			orphanRemoval = true)
	private List<AutenticacionRol> autenticacionRoles = new ArrayList<>();
	
}
