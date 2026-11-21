package eventoitch.autenticacion.config;

import java.util.ArrayList;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import eventoitch.autenticacion.client.UsuarioClient;
import eventoitch.autenticacion.dto.response.UsuarioResponseDto;
import eventoitch.autenticacion.entity.Autenticacion;
import eventoitch.autenticacion.entity.AutenticacionRol;
import eventoitch.autenticacion.entity.AutenticacionRolId;
import eventoitch.autenticacion.entity.Rol;
import eventoitch.autenticacion.repository.AutenticacionRepository;
import eventoitch.autenticacion.repository.AutenticacionRolRepository;
import eventoitch.autenticacion.repository.RolRepository;

@Configuration
public class RolConfig {

	@Value("${auth.admin.username}")
	private String adminUsername;
	@Value("${auth.admin.password}")
	private String adminPassword;
	
	@Bean
	@ConditionalOnProperty(
			name = "auth.admin.initialize",
			havingValue = "true",
			matchIfMissing = true)
	org.springframework.context.ApplicationListener<org.springframework.boot.context.event.ApplicationReadyEvent> crearConfiguracionBase(
			RolRepository rolRepository,
			AutenticacionRepository autenticacionRepository,
			AutenticacionRolRepository autenticacionRolRepository,
			PasswordEncoder passwordEncoder,
			UsuarioClient usuarioClient) {
		return (event) -> Thread.ofVirtual().name("inicializacion-admin").start(() -> {
			if(adminUsername.isBlank() || adminPassword.length()<12) throw new IllegalStateException("Configure AUTH_ADMIN_USERNAME y AUTH_ADMIN_PASSWORD (minimo 12 caracteres) para inicializar");
Rol rolUsuario = crearRolSiNoExiste(rolRepository, "ROLE_USUARIO",
					"Permisos generales de usuarios autenticados");
			crearRolSiNoExiste(rolRepository, "ROLE_ESTUDIANTE",
					"Permisos correspondientes a estudiantes");
			crearRolSiNoExiste(rolRepository, "ROLE_DOCENTE",
					"Permisos correspondientes a docentes");
			crearRolSiNoExiste(rolRepository, "ROLE_INVITADO",
					"Permisos correspondientes a invitados");
			crearRolSiNoExiste(rolRepository, "ROLE_ORGANIZADOR",
					"Permisos para la gestion de eventos");
			Rol rolAdmin = crearRolSiNoExiste(rolRepository, "ROLE_ADMIN",
					"Permisos administrativos globales");

			UsuarioResponseDto usuarioAdministrador =
					buscarUsuarioAdministrador(usuarioClient);
			Autenticacion autenticacionAdministrador = crearOActualizarAdministrador(
					usuarioAdministrador.getUsuarioId(),
					autenticacionRepository,
					passwordEncoder);
			asignarRolSiNoExiste(autenticacionAdministrador, rolUsuario,
					autenticacionRolRepository);
			asignarRolSiNoExiste(autenticacionAdministrador, rolAdmin,
					autenticacionRolRepository);
		});
	}
	
	private Rol crearRolSiNoExiste(RolRepository rolRepository,
			String nombre, String descripcion) {
		return rolRepository.findByNombre(nombre)
				.orElseGet(() -> rolRepository.save(new Rol(
						null, nombre, descripcion, true, new ArrayList<>())));
	}

	private UsuarioResponseDto buscarUsuarioAdministrador(
			UsuarioClient usuarioClient) {
		UsuarioResponseDto administrador = null;
        for(int intento=0;intento<60;intento++) {
            try { administrador=usuarioClient.buscarAdministradorBase();break; }
            catch(feign.FeignException ex) {
                if(intento==59 || ex.status()==404)throw ex;
                try {Thread.sleep(2000);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new IllegalStateException(interrupted);}
            }
        }
		if (!Boolean.TRUE.equals(administrador.getEstatus())
				|| !"Administrador".equalsIgnoreCase(
						administrador.getCategoriaUsuario())) {
			throw new IllegalStateException(
					"El usuario administrador base no esta activo o no tiene la categoria correcta");
		}
		return administrador;
	}

	private Autenticacion crearOActualizarAdministrador(
			Long usuarioId,
			AutenticacionRepository autenticacionRepository,
			PasswordEncoder passwordEncoder) {
		Optional<Autenticacion> porUsername =
				autenticacionRepository.findByUsername(adminUsername);
		Optional<Autenticacion> porUsuario =
				autenticacionRepository.findByUsuarioId(usuarioId);

		if (porUsername.isPresent() && porUsuario.isPresent()
				&& !porUsername.get().getId().equals(porUsuario.get().getId())) {
			throw new IllegalStateException(
					"El username y el usuario administrador pertenecen a autenticaciones diferentes");
		}

		Autenticacion autenticacion = porUsername
				.or(() -> porUsuario)
				.orElseGet(() -> new Autenticacion(
						null,
						usuarioId,
						adminUsername,
						passwordEncoder.encode(adminPassword),
						null,
						new ArrayList<>()));

		autenticacion.setUsuarioId(usuarioId);
		autenticacion.setUsername(adminUsername);
		return autenticacionRepository.save(autenticacion);
	}

	private void asignarRolSiNoExiste(
			Autenticacion autenticacion,
			Rol rol,
			AutenticacionRolRepository autenticacionRolRepository) {
		AutenticacionRolId id = new AutenticacionRolId(
				autenticacion.getId(), rol.getId());
		if (!autenticacionRolRepository.existsById(id)) {
			autenticacionRolRepository.save(new AutenticacionRol(
					id, autenticacion, rol));
		}
	}
}




