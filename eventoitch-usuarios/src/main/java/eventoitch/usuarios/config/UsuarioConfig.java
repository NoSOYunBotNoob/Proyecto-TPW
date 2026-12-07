package eventoitch.usuarios.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.TipoUsuario;
import eventoitch.usuarios.repository.UsuarioRepository;

@Configuration
public class UsuarioConfig {

	@Value("${admin.user.email}")
	private String adminEmail;

	@Bean
	CommandLineRunner crearUsuarioAdministradorBase(UsuarioRepository usuarioRepository) {
		return args -> {
			Usuario administrador = usuarioRepository.findFirstByEmail(adminEmail)
					.orElseGet(() -> usuarioRepository.save(new Usuario(
							null,
							"Administrador",
							"Sistema",
							adminEmail,
							null,
							null,
							true,
							TipoUsuario.ADMINISTRADOR)));

			if (administrador.getTipoUsuario() != TipoUsuario.ADMINISTRADOR) {
				throw new IllegalStateException(
						"El correo del administrador base pertenece a otro tipo de usuario");
			}
		};
	}
}
