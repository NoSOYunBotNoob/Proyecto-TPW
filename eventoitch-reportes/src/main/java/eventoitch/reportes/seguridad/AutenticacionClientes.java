package eventoitch.reportes.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import feign.RequestInterceptor;

@Configuration
public class AutenticacionClientes {

	@Bean
	RequestInterceptor identidadServicio(TokenServicio tokenServicio) {
		return request -> {
			request.removeHeader("Authorization");
			request.header("Authorization", "Bearer " + tokenServicio.obtener());
		};
	}
}
