package com.eventoitch.security;

import com.eventoitch.client.SesionesAutenticacionClient;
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
        com.eventoitch.service.InscripcionService dominio) throws Exception {
        PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
        http.cors(Customizer.withDefaults()).csrf(csrf->csrf.disable())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c->c.disable()).formLogin(f->f.disable()).httpBasic(b->b.disable()).logout(l->l.disable())
            .authorizeHttpRequests(auth->auth
            .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
            .requestMatchers(paths.matcher("/actuator/health"), paths.matcher("/actuator/health/**")).permitAll()
            .requestMatchers(org.springframework.web.cors.CorsUtils::isPreFlightRequest).permitAll()
            .requestMatchers(paths.matcher(HttpMethod.POST, "/api/inscripciones/solicitudes-participacion"))
            .access((a, c) -> new AuthorizationDecision(permitir(a.get(), c, List.of("DOCENTE","GENERAL_INVITADO"), false, () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/solicitudes-participacion/me"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/solicitudes-participacion/me"),
            paths.matcher(HttpMethod.GET, "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}/cancelar"))
            .access((a, c) -> new AuthorizationDecision(permitir(a.get(), c, List.of("USUARIO"), false, () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/solicitudes-participacion/evento/{eventoId:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/solicitudes-participacion/evento/{eventoId:-?[0-9]+}"),
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}/decision"))
            .access((a, c) -> new AuthorizationDecision(permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false, () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/coordinacion/agendas/{id:-?[0-9]+}/sesiones/{original}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/inscripciones/coordinacion/agendas/{id:-?[0-9]+}/sesiones/{original}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/coordinacion/eventos/{id:-?[0-9]+}/cancelar"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/coordinacion/eventos/{id:-?[0-9]+}/sede"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/agendas/{agendaId:-?[0-9]+}/activas"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/agendas/{agendaId:-?[0-9]+}/activas"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/coordinacion/agendas/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/inscripciones/coordinacion/agendas/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/historial/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/historial/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripcion/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripcion/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of(), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.PUT, "/api/inscripciones/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR"), false,
            () -> dominio.puedeAccederInscripcion(numero(c.getVariables().get("id")), false))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/estado/{estado}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/estado/{estado}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE","DOCENTE","GENERAL_INVITADO"), false,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/estudiante/{estudianteId:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/estudiante/{estudianteId:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE","DOCENTE","GENERAL_INVITADO"), false,
            () -> dominio.puedeConsultarAlumno(numero(c.getVariables().get("estudianteId"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/evento/{eventoId:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/evento/{eventoId:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE"), false,
            () -> dominio.puedeConsultarInscripcionesEvento())))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/{id:-?[0-9]+}"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE","DOCENTE","GENERAL_INVITADO"), true,
            () -> dominio.puedeConsultarInscripcion(numero(c.getVariables().get("id"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.DELETE, "/api/inscripciones/{id:-?[0-9]+}"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE","DOCENTE","GENERAL_INVITADO"), false,
            () -> dominio.puedeAccederInscripcion(numero(c.getVariables().get("id")), true))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones/buscar"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones/buscar"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE","DOCENTE","GENERAL_INVITADO"), true,
            () -> dominio.puedeBuscarInscripcion(numero(c.getRequest().getParameter("estudianteId")), numero(c.getRequest().getParameter("eventoId"))))))
            .requestMatchers(
            paths.matcher(HttpMethod.GET, "/api/inscripciones"),
            paths.matcher(HttpMethod.HEAD, "/api/inscripciones"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ADMINISTRADOR","ORGANIZADOR","ESTUDIANTE","DOCENTE","GENERAL_INVITADO"), true,
            () -> true)))
            .requestMatchers(
            paths.matcher(HttpMethod.POST, "/api/inscripciones"))
            .access((a, c) -> new AuthorizationDecision(
            permitir(a.get(), c, List.of("ESTUDIANTE"), false,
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
