package com.eventoitchagenda.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ResponseStatusException;

/** JWT de usuarios y HTTP Basic para servicios; ambas identidades se validan localmente. */
@Configuration
@EnableWebSecurity
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityConfig {

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${jwt.public-key-location:classpath:keys/public.pem}") String location,
            @Value("${jwt.issuer:eventoitch-autenticacion}") String issuer,
            @Value("${jwt.audience:eventoitch-api}") String audience) throws Exception {
        if (!location.startsWith("classpath:") && !location.startsWith("file:")) {
            throw new IllegalArgumentException("JWT_PUBLIC_KEY_LOCATION debe ser classpath: o file:");
        }
        NimbusJwtDecoder decoder;
        try (var input = new DefaultResourceLoader().getResource(location).getInputStream()) {
            decoder = NimbusJwtDecoder.withPublicKey(RsaKeyConverters.x509().convert(input))
                    .signatureAlgorithm(SignatureAlgorithm.RS256).build();
        }
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), jwt -> {
                    List<String> roles = jwt.getClaimAsStringList("roles");
                    if (!jwt.getAudience().contains(audience)
                            || jwt.getExpiresAt() == null || jwt.getIssuedAt() == null
                            || !jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                            || jwt.getIssuedAt().isAfter(Instant.now().plusSeconds(60))
                            || !(jwt.getClaim("usuarioId") instanceof Number id) || id.longValue() <= 0
                            || "service".equals(jwt.getClaimAsString("tipo"))
                            || roles == null || roles.stream().anyMatch(role -> !role.startsWith("ROLE_"))) {
                        return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                                "invalid_token", "Identidad, roles, audiencia o vigencia invalida", null));
                    }
                    return OAuth2TokenValidatorResult.success();
                }));
        return decoder;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService serviceUsers(Environment environment, PasswordEncoder encoder) {
        var users = new InMemoryUserDetailsManager();
        // Solo se cargan los emisores con permisos en este receptor. Vacio = acceso deshabilitado.
        for (String id : List.<String>of("asistencia", "constancias", "eventos", "inscripciones", "qr", "reportes")) {
            String variable = "SERVICE_" + id.toUpperCase(java.util.Locale.ROOT) + "_SECRET";
            String secret = environment.getProperty(variable, "");
            if (!secret.isBlank()) {
                if (secret.length() < 32 || secret.getBytes(StandardCharsets.UTF_8).length > 72) {
                    throw new IllegalStateException(variable + " debe tener al menos 32 caracteres y como maximo 72 bytes");
                }
                users.createUser(User.withUsername(id).password(encoder.encode(secret))
                        .authorities("SERVICE_" + id.toUpperCase(java.util.Locale.ROOT)).build());
            }
        }
        return users;
    }

    @Bean
    RequestInterceptor serviceCredentials(@Value("${SERVICE_AGENDA_SECRET:}") String secret) {
        return request -> {
            if (secret.isBlank()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Configure SERVICE_AGENDA_SECRET para las llamadas internas");
            }
            request.removeHeader(HttpHeaders.AUTHORIZATION);
            request.header(HttpHeaders.AUTHORIZATION, "Basic " + HttpHeaders.encodeBasicAuth(
                    "agenda", secret, StandardCharsets.UTF_8));
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable).cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/agenda/evaluaciones-clima")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/disponibilidad")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/qr/pendientes")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/sesiones")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/avisos")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR", "SERVICE_REPORTES")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR", "SERVICE_REPORTES")
                        .requestMatchers(HttpMethod.POST, "/api/agenda")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.POST, "/api/agenda/")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/agenda/espacios/{id}/ubicacion-clima")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.POST, "/api/agenda/sesiones/{id}/evaluar-clima")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.POST, "/interno/agenda/{id}/prever-ampliacion")
                                .hasAnyAuthority("SERVICE_INSCRIPCIONES")
                        .requestMatchers(HttpMethod.PUT, "/api/agenda/evento/{idEvento}/cancelar")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR", "SERVICE_EVENTOS")
                        .requestMatchers(HttpMethod.PUT, "/interno/agenda/evento/{id}/cancelar")
                                .hasAnyAuthority("SERVICE_INSCRIPCIONES")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/{id}/sesiones/historial")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/evento/{idEvento}")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/{id}/sesiones")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR", "SERVICE_REPORTES")
                        .requestMatchers(HttpMethod.DELETE, "/interno/agenda/{id}")
                                .hasAnyAuthority("SERVICE_INSCRIPCIONES")
                        .requestMatchers(HttpMethod.PUT, "/interno/agenda/{id}")
                                .hasAnyAuthority("SERVICE_INSCRIPCIONES")
                        .requestMatchers(HttpMethod.DELETE, "/api/agenda/{id}")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.GET, "/api/agenda/{id}")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ESTUDIANTE", "ROLE_INVITADO", "ROLE_ORGANIZADOR", "ROLE_USUARIO", "SERVICE_ASISTENCIA", "SERVICE_CONSTANCIAS", "SERVICE_EVENTOS", "SERVICE_INSCRIPCIONES", "SERVICE_QR", "SERVICE_REPORTES")
                        .requestMatchers(HttpMethod.PUT, "/api/agenda/{id}")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/agenda/{id}/sesiones/{fechaOriginal}")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/agenda/{id}/sesiones/{fechaOriginal}")
                                .hasAnyAuthority("ROLE_ADMIN", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                        .requestMatchers(HttpMethod.DELETE, "/interno/agenda/{id}/sesiones/{original}")
                                .hasAnyAuthority("SERVICE_INSCRIPCIONES")
                        .requestMatchers(HttpMethod.PUT, "/interno/agenda/{id}/sesiones/{original}")
                                .hasAnyAuthority("SERVICE_INSCRIPCIONES")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://localhost:3000}") String origins) {
        var configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        configuration.setExposedHeaders(List.of("Location", "Content-Disposition"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    public static boolean personal() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream().anyMatch(authority ->
                        authority.getAuthority().startsWith("SERVICE_")
                        || Set.of("ROLE_ADMIN", "ROLE_ORGANIZADOR", "ROLE_DOCENTE").contains(authority.getAuthority()));
    }

    public static Long usuarioId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)
                || !(jwt.getClaim("usuarioId") instanceof Number id) || id.longValue() <= 0) {
            throw new AccessDeniedException("Se requiere identidad de usuario");
        }
        return id.longValue();
    }

    public static void propio(Long id) {
        if (!personal() && !java.util.Objects.equals(usuarioId(), id)) {
            throw new AccessDeniedException("El recurso pertenece a otro usuario");
        }
    }

    public static void propioEstricto(Long id) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !java.util.Objects.equals(usuarioId(), id)) {
            throw new AccessDeniedException("El recurso pertenece a otro usuario");
        }
    }

    // Evita que los manejadores generales de negocio conviertan un rechazo de seguridad en 500.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("mensaje", "No tienes permiso para acceder a este recurso"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("mensaje",
                exception.getReason() == null ? "Solicitud rechazada" : exception.getReason()));
    }
}