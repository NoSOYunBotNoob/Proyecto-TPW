package com.eventoitchagenda.security;

import com.eventoitchagenda.client.SesionesAutenticacionClient;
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
        com.eventoitchagenda.service.AgendaService dominio) throws Exception {
        PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
        http.cors(Customizer.withDefaults()).csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c -> c.disable()).formLogin(f -> f.disable()).httpBasic(b -> b.disable()).logout(l -> l.disable())
            .authorizeHttpRequests(auth -> auth
            .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
            .requestMatchers(paths.matcher("/actuator/health"), paths.matcher("/actuator/health/**")).permitAll()
            .requestMatchers(org.springframework.web.cors.CorsUtils::isPreFlightRequest).permitAll()
            .requestMatchers(paths.matcher(HttpMethod.GET, "/api/agenda/internal/programacion-publicable"), paths.matcher(HttpMethod.HEAD, "/api/agenda/internal/programacion-publicable"))
            .access((a, c) -> new AuthorizationDecision(permitir(a.get(), c, List.of(), true, () -> true)))
            .requestMatchers(paths.matcher(HttpMethod.GET, "/api/publico/agendas"), paths.matcher(HttpMethod.HEAD, "/api/publico/agendas")).permitAll()
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/interno/agenda/{id:-?[0-9]+}/sesiones/{original}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/interno/agenda/{id:-?[0-9]+}/sesiones/{original}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/interno/agenda/evento/{id:-?[0-9]+}/cancelar"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/interno/agenda/evento/{id:-?[0-9]+}/sede"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/interno/agenda/{id:-?[0-9]+}/prever-ampliacion"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/interno/agenda/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/interno/agenda/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/agenda/espacios/{id:-?[0-9]+}/ubicacion-clima"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/agenda/{id:-?[0-9]+}/sesiones/{fechaOriginal}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/agenda/{id:-?[0-9]+}/sesiones/{fechaOriginal}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/{id:-?[0-9]+}/sesiones/historial"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/{id:-?[0-9]+}/sesiones/historial"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), true,
            () -> dominio.puedeGestionarAgenda(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/agenda/evento/{idEvento:-?[0-9]+}/cancelar"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/agenda/evento/{idEvento:-?[0-9]+}/sede"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/agenda/sesiones/{id:-?[0-9]+}/evaluar-clima"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/qr/pendientes"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/qr/pendientes"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/agenda/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> dominio.puedeGestionarAgenda(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/agenda/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> dominio.puedeGestionarAgenda(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/avisos"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/avisos"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/evaluaciones-clima"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/evaluaciones-clima"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/agenda"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/{id:-?[0-9]+}/sesiones"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/{id:-?[0-9]+}/sesiones"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/evento/{idEvento:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/evento/{idEvento:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/disponibilidad"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/disponibilidad"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda/sesiones"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda/sesiones"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/agenda"),
            paths.matcher(HttpMethod.HEAD, "/api/agenda"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"), true,
            () -> true)))
            .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.bearerTokenResolver(request -> com.eventoitchagenda.config.RutasPublicas.esLectura(request.getMethod(), request.getRequestURI().substring(request.getContextPath().length()))
            ? null : new org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver().resolve(request)).jwt(j -> j.decoder(localJwtDecoder).jwtAuthenticationConverter(autoridadesJwt)))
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
        } catch (org.springframework.dao.DataAccessException | org.springframework.transaction.TransactionException ex) {
            context.getRequest().setAttribute("seguridad.errorStatus", 503);
            return false;
        }
    }

    private static Long numero(String valor) {
        try { return valor == null ? null : Long.valueOf(valor); }
        catch (NumberFormatException ex) { return null; }
    }
}
