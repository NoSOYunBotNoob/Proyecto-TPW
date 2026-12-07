package eventoitch.autenticacion.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import eventoitch.autenticacion.client.UsuarioClient;
import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.repository.AutenticacionRepository;
import eventoitch.autenticacion.service.impl.AutenticacionServiceImpl;

/** Alta inicial optativa: nunca cambia credenciales ni reasigna una cuenta existente. */
@Configuration
public class AdministradorInicialConfig {
    @Bean
    @ConditionalOnProperty(name="auth.admin.initialize",havingValue="true")
    ApplicationListener<ApplicationReadyEvent> inicializarAdministrador(
            @Value("${auth.admin.username}") String username,
            @Value("${auth.admin.password}") String password,
            UsuarioClient usuarios,AutenticacionRepository cuentas,AutenticacionServiceImpl service) {
        return event -> {
            if(username.isBlank() || password.length()<12 || password.length()>72)
                throw new IllegalStateException("Configure AUTH_ADMIN_USERNAME y AUTH_ADMIN_PASSWORD (12 a 72 caracteres)");
            var administrador=usuarios.buscarAdministradorBase();
            if(administrador==null || !Boolean.TRUE.equals(administrador.getEstatus())
                    || !"ADMINISTRADOR".equals(administrador.getTipoUsuario()))
                throw new IllegalStateException("El administrador base debe existir y estar activo en Usuarios");
            var porNombre=cuentas.findByUsername(username);
            var porUsuario=cuentas.findByUsuarioId(administrador.getUsuarioId());
            if(porNombre.isPresent() || porUsuario.isPresent()) {
                if(porNombre.isEmpty() || porUsuario.isEmpty() || !porNombre.get().getId().equals(porUsuario.get().getId()))
                    throw new IllegalStateException("El username y administrador base no corresponden a la misma cuenta");
                return;
            }
            var dto=new AutenticacionRequestDto();
            dto.setUsuarioId(administrador.getUsuarioId());dto.setUsername(username);dto.setPassword(password);dto.setAprobada(true);
            service.crearAutenticacion(dto);
        };
    }
}
