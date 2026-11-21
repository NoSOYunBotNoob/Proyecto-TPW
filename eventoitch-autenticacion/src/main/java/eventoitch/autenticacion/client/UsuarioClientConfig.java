package eventoitch.autenticacion.client;

import org.springframework.context.annotation.Bean;

import eventoitch.autenticacion.security.JwtService;
import feign.RequestInterceptor;

public class UsuarioClientConfig {

	@Bean
	RequestInterceptor serviceTokenInterceptor(JwtService jwtService) {
		return (requestTemplate) -> requestTemplate.header(
				"Authorization",
				"Bearer " + jwtService.generarTokenServicio());
	}
}
