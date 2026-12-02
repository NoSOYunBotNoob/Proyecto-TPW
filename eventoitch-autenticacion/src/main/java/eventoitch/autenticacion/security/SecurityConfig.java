package eventoitch.autenticacion.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Value("${jwt.issuer}")
	private String issuer;
	@Value("${jwt.audience}")
	private String audience;

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable).cors(c -> {
		}).sessionManagement((session) -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests((authorize) -> authorize
						.requestMatchers(HttpMethod.GET, "/api/autenticaciones/internal/usuarios/*/roles")
						.hasAuthority("SERVICE_EVENTOS").requestMatchers("/actuator/health", "/actuator/health/**")
						.permitAll().requestMatchers(HttpMethod.POST, "/api/autenticaciones", "/api/autenticaciones/")
						.hasRole("ADMIN").requestMatchers(HttpMethod.GET, "/api/autenticaciones/me")
						.hasAnyRole("USUARIO", "ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR", "ADMIN")
						.requestMatchers(HttpMethod.PUT, "/api/autenticaciones/me")
						.hasAnyRole("USUARIO", "ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR", "ADMIN")
						.requestMatchers("/api/autenticaciones/*/roles/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.GET, "/api/autenticaciones", "/api/autenticaciones/",
								"/api/autenticaciones/*")
						.hasRole("ADMIN").requestMatchers(HttpMethod.PUT, "/api/autenticaciones/*").hasRole("ADMIN")
						.requestMatchers(HttpMethod.DELETE, "/api/autenticaciones/*").hasRole("ADMIN")
						.requestMatchers("/api/roles", "/api/roles/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/autenticaciones/login", "/api/autenticaciones/login/")
						.permitAll().requestMatchers("/.well-known/jwks.json", "/error").permitAll().anyRequest()
						.denyAll())
				.httpBasic(Customizer.withDefaults())
				.oauth2ResourceServer(
						(oauth2) -> oauth2.jwt((jwt) -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	UserDetailsService serviceUsers(@Value("${SERVICE_EVENTOS_SECRET:}") String secret, PasswordEncoder encoder) {
		var users = new InMemoryUserDetailsManager();
		if (!secret.isBlank()) {
			if (secret.length() < 32 || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
				throw new IllegalStateException("SERVICE_EVENTOS_SECRET debe tener al menos 32 caracteres y como maximo 72 bytes");
			}
			users.createUser(User.withUsername("eventos").password(encoder.encode(secret))
					.authorities("SERVICE_EVENTOS").build());
		}
		return users;
	}

	@Bean
	JwtEncoder jwtEncoder(RSAKey rsaKey) {
		JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new com.nimbusds.jose.jwk.JWKSet(rsaKey));
		return new NimbusJwtEncoder(jwkSource);
	}

	@Bean
	JwtDecoder jwtDecoder(RSAKey rsaKey) throws Exception {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey())
				.signatureAlgorithm(SignatureAlgorithm.RS256).build();
		OAuth2TokenValidator<Jwt> issuerValidator = JwtValidators.createDefaultWithIssuer(issuer);
		OAuth2TokenValidator<Jwt> audienceValidator = (token) -> {
			var roles = token.getClaimAsStringList("roles");
			if (token.getAudience().contains(audience) && token.getExpiresAt() != null
					&& token.getIssuedAt() != null && token.getExpiresAt().isAfter(token.getIssuedAt())
					&& !token.getIssuedAt().isAfter(java.time.Instant.now().plusSeconds(60))
					&& token.getClaim("usuarioId") instanceof Number id && id.longValue() > 0
					&& !"service".equals(token.getClaimAsString("tipo")) && roles != null
					&& roles.stream().allMatch(role -> role.startsWith("ROLE_"))) {
				return OAuth2TokenValidatorResult.success();
			}
			return OAuth2TokenValidatorResult
					.failure(new OAuth2Error("invalid_token", "El token no esta dirigido a EventoITCH", null));
		};
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuerValidator, audienceValidator));
		return decoder;
	}

	private JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
		authoritiesConverter.setAuthoritiesClaimName("roles");
		authoritiesConverter.setAuthorityPrefix("");
		JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
		authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
		return authenticationConverter;
	}
}
