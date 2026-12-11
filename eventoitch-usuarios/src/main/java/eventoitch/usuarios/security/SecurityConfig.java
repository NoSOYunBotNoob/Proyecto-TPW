package eventoitch.usuarios.security;

import eventoitch.usuarios.client.SesionesAutenticacionClient;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    @Bean
    JwtDecoder localJwtDecoder(JwtUsuarios usuarios, TokenInternoService internos) {
        return token-> {
            try {
                return internos.decoder().decode(token);
            } catch (JwtException noEsInterno) {
                return usuarios.validar(token);
            }
        };
    }
    @Bean
    JwtAuthenticationConverter autoridadesJwt() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if ("service".equals(jwt.getClaimAsString("token_use")))
                return List.of(new SimpleGrantedAuthority("SERVICE_INTERNO"));
            return jwt.getClaimAsStringList("roles").stream()
                .map(rol -> (org.springframework.security.core.GrantedAuthority)new SimpleGrantedAuthority(rol)).toList();
        });
        return converter;
    }
    @Bean
    SecurityFilterChain seguridadHttpChain(HttpSecurity http, JwtDecoder localJwtDecoder,
        JwtAuthenticationConverter autoridadesJwt,
        SesionesAutenticacionClient sesiones,
        eventoitch.usuarios.service.UsuarioService dominio) throws Exception {
        PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
        http.cors(Customizer.withDefaults()).csrf(csrf->csrf.disable())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c->c.disable()).formLogin(f->f.disable()).httpBasic(b->b.disable()).logout(l->l.disable())
            .authorizeHttpRequests(auth->auth
            .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
            .requestMatchers(paths.matcher("/actuator/health"), paths.matcher("/actuator/health/**")).permitAll()
            .requestMatchers(org.springframework.web.cors.CorsUtils::isPreFlightRequest).permitAll()
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/usuarios/admin-base"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/usuarios/internal/registro/validar"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/usuarios/internal/registro"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/usuarios/internal/registro/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/internal/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/internal/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/admin-base"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/admin-base"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/usuarios/{id:-?[0-9]+}/organizador"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/email/{email}"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/email/{email}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/nombre/{nombre}"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/nombre/{nombre}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/telefono/{telefono}"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/telefono/{telefono}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/docentes/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/docentes/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/docentes/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/docentes/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/docentes/activos"),
            paths.matcher(HttpMethod.HEAD, "/api/docentes/activos"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/estudiantes/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/estudiantes/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/estudiantes/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/estudiantes/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/estudiantes/activos"),
            paths.matcher(HttpMethod.HEAD, "/api/estudiantes/activos"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/usuarios/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/usuarios/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/activos"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/activos"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/docentes"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/docentes"),
            paths.matcher(HttpMethod.HEAD, "/api/docentes"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/estudiantes"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/estudiantes"),
            paths.matcher(HttpMethod.HEAD, "/api/estudiantes"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/usuarios"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/organizadores/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/organizadores/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/organizadores"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/organizadores"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/docentes/me"),
            paths.matcher(HttpMethod.HEAD, "/api/docentes/me"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","DOCENTE"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/estudiantes/me"),
            paths.matcher(HttpMethod.HEAD, "/api/estudiantes/me"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ESTUDIANTE"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/usuarios/{id:-?[0-9]+}/foto"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"), false,
            () -> dominio.puedeAccederPerfil(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/{id:-?[0-9]+}/foto"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/{id:-?[0-9]+}/foto"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"), false,
            () -> dominio.puedeAccederPerfil(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/usuarios/{id:-?[0-9]+}/foto"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"), false,
            () -> dominio.puedeAccederPerfil(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/usuarios/me"),
            paths.matcher(HttpMethod.HEAD, "/api/usuarios/me"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"), false,
            () -> true)))
            .anyRequest().denyAll())
            .oauth2ResourceServer(o->o.jwt(j->j.decoder(localJwtDecoder).jwtAuthenticationConverter(autoridadesJwt)))
            .exceptionHandling(e->e.accessDeniedHandler((request, response, error)-> {
            Object status = request.getAttribute("seguridad.errorStatus");
            response.sendError(status instanceof Integer codigo?codigo:403);
        }));
        http.addFilterAfter(new ValidacionSesionFilter(token -> sesiones.validar(token)),
            BearerTokenAuthenticationFilter.class);
        return http.build();
    }
    private static boolean permitir(Authentication authentication, RequestAuthorizationContext context,
        List<String> roles, boolean interno, java.util.function.BooleanSupplier comprobarRecurso) {
        if (authentication == null || !authentication.isAuthenticated()) { return false; }
        boolean servicio = authentication.getAuthorities().stream()
            .anyMatch(autoridad -> autoridad.getAuthority().equals("SERVICE_INTERNO"));
        if (servicio) { return interno; }
        boolean autorizado = authentication.getAuthorities().stream()
            .anyMatch(autoridad -> roles.contains(autoridad.getAuthority().replaceFirst("^ROLE_", "")));
        if (!autorizado) { return false; }
        try {
            return Identidad.administrador() || comprobarRecurso.getAsBoolean();
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            context.getRequest().setAttribute("seguridad.errorStatus", ex.getStatusCode().value());
            return false;
        }
    }

    private static Long numero(String valor) {
        try { return valor == null ? null : Long.valueOf(valor); }
        catch (NumberFormatException ex) { return null; }
    }
}
