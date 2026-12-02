package eventoitch.autenticacion.client;

import org.springframework.context.annotation.Bean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import feign.RequestInterceptor;

public class UsuarioClientConfig {

	@Bean
	RequestInterceptor serviceCredentials(@Value("${SERVICE_AUTH_SECRET:}") String secret) {
		return request -> {
			if (secret.isBlank()) {
				throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
						"Configure SERVICE_AUTH_SECRET para consultar Usuarios");
			}
			request.removeHeader(HttpHeaders.AUTHORIZATION);
			request.header(HttpHeaders.AUTHORIZATION, "Basic " + HttpHeaders.encodeBasicAuth(
					"auth", secret, java.nio.charset.StandardCharsets.UTF_8));
		};
	}
}
