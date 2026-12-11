package eventoitch.reportes.security;

import eventoitch.reportes.client.SesionesAutenticacionClient;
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
        return token -> {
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
        eventoitch.reportes.service.ReporteService dominio) throws Exception {
        PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
        http.cors(Customizer.withDefaults()).csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c -> c.disable()).formLogin(f -> f.disable()).httpBasic(b -> b.disable()).logout(l -> l.disable())
            .authorizeHttpRequests(auth -> auth
            .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
            .requestMatchers(paths.matcher("/actuator/health"), paths.matcher("/actuator/health/**")).permitAll()
            .requestMatchers(org.springframework.web.cors.CorsUtils::isPreFlightRequest).permitAll()
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/categorias/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/categorias/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/espacios/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/espacios/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/eventos/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/eventos/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/inscripciones/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/inscripciones/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/categorias"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/categorias"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/espacios"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/espacios"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/eventos"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/eventos"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/inscripciones"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/inscripciones"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/asistencias/evento/{idEvento:-?[0-9]+}/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/asistencias/evento/{idEvento:-?[0-9]+}/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE"), false,
            () -> dominio.puedeConsultarAsistenciaEvento(numero(c.getVariables().get("idEvento"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), false,
            () -> dominio.puedeConsultarParticipacion(numero(c.getVariables().get("estudianteId")), numero(c.getRequest().getParameter("eventoId"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), false,
            () -> dominio.puedeConsultarParticipacion(numero(c.getVariables().get("estudianteId")), numero(c.getRequest().getParameter("eventoId"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/asistencia/pdf"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/asistencia/pdf"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/reportes/asistencia"),
            paths.matcher(HttpMethod.HEAD, "/api/reportes/asistencia"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE"), false,
            () -> true)))
            .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.decoder(localJwtDecoder).jwtAuthenticationConverter(autoridadesJwt)))
            .exceptionHandling(e -> e.accessDeniedHandler((request, response, error) -> {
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
