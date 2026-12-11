package eventoitch.autenticacion.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import eventoitch.autenticacion.service.RolService;
import eventoitch.autenticacion.service.AutenticacionService;

@Configuration
public class RolConfig {
    @Bean
    CommandLineRunner inicializarAutenticacion(RolService service, AutenticacionService autenticacion,
            @Value("${auth.admin.initialize:false}") boolean inicializarAdministrador,
            @Value("${auth.admin.username:}") String username,
            @Value("${auth.admin.password:}") String password) {
        return args -> {
            service.inicializarCatalogo();
            if (inicializarAdministrador) {
                autenticacion.inicializarAdministrador(username, password);
            }
        };
    }
}
