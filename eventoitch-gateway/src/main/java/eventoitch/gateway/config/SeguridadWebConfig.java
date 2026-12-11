package eventoitch.gateway.config;

import java.util.Arrays;
import java.util.List;
import java.nio.charset.StandardCharsets;

import eventoitch.gateway.sesion.CookieSesionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.csrf.CookieServerCsrfTokenRepository;
import org.springframework.security.web.server.savedrequest.NoOpServerRequestCache;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

@Configuration
public class SeguridadWebConfig {
    @Bean
    ReactiveAuthenticationManager sinAutenticacionDuplicada() {
        // Evita usuarios/password generados por autoconfiguracion. El dominio valida el JWT.
        return authentication -> Mono.empty();
    }

    @Bean
    CookieServerCsrfTokenRepository csrfRepository(CookieSesionService cookies) {
        CookieServerCsrfTokenRepository repository = new CookieServerCsrfTokenRepository();
        repository.setCookieName(cookies.secure() ? "__Host-eventoitch_csrf" : "eventoitch_csrf_local");
        repository.setCookiePath("/");
        repository.setCookieCustomizer(builder -> builder.httpOnly(true).secure(cookies.secure())
                .sameSite(cookies.sameSite()).path("/"));
        return repository;
    }

    @Bean
    UrlBasedCorsConfigurationSource corsSource(@Value("${gateway.web.allowed-origins}") String origins) {
        List<String> permitidos = Arrays.stream(origins.split(",")).map(String::trim)
                .filter(origin -> !origin.isBlank()).toList();
        if (permitidos.isEmpty() || permitidos.stream().anyMatch(origin -> origin.contains("*"))) {
            throw new IllegalArgumentException("CORS requiere origenes explicitos");
        }
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(permitidos);
        cors.setAllowedMethods(List.of("GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "Accept", "X-XSRF-TOKEN", "Idempotency-Key"));
        cors.setExposedHeaders(List.of("Content-Disposition"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    SecurityWebFilterChain seguridadWeb(ServerHttpSecurity http,
            CookieServerCsrfTokenRepository repository, UrlBasedCorsConfigurationSource corsSource) {
        // Sin login/roles duplicados: el filtro de cookie transporta y los proveedores autorizan.
        return http.httpBasic(config -> config.disable()).formLogin(config -> config.disable())
                .logout(config -> config.disable())
                .requestCache(config -> config.requestCache(NoOpServerRequestCache.getInstance()))
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .cors(config -> config.configurationSource(corsSource))
                .csrf(config -> config.csrfTokenRepository(repository).accessDeniedHandler((exchange, error) -> {
                    exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                    exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    byte[] body = "{\"codigo\":\"CSRF_INVALIDO\"}".getBytes(StandardCharsets.UTF_8);
                    return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
                }))
                .authorizeExchange(config -> config
                        .pathMatchers("/actuator/health", "/actuator/health/**", "/backend/**").permitAll()
                        .anyExchange().denyAll())
                .build();
    }
}
