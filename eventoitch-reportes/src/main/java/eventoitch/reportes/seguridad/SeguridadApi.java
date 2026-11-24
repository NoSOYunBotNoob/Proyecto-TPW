package eventoitch.reportes.seguridad;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SeguridadApi {

	@Bean
	@LoadBalanced
	RestTemplate discoveryHttp() {
		return directHttp();
	}

	static RestTemplate directHttp() {
		JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
				java.net.http.HttpClient.newBuilder()
						.connectTimeout(Duration.ofSeconds(3)).build());
		factory.setReadTimeout(Duration.ofSeconds(5));
		return new RestTemplate(factory);
	}

	@Bean
	JwtDecoder jwtDecoder(
			@Value("${jwt.jwk-set-uri:http://eventoitch-autenticacion/.well-known/jwks.json}") String jwkSetUri,
			@Value("${jwt.issuer:eventoitch-autenticacion}") String issuer,
			@Value("${jwt.audience:eventoitch-api}") String audience,
			@Qualifier("discoveryHttp") RestTemplate discoveryHttp) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
				.restOperations(jwkSetUri.startsWith("http://eventoitch-autenticacion/")
						? discoveryHttp : directHttp())
				.jwsAlgorithm(SignatureAlgorithm.RS256).build();
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(issuer), jwt -> {
					if (!jwt.getAudience().contains(audience)
							|| jwt.getExpiresAt() == null || jwt.getIssuedAt() == null
							|| !(jwt.getClaim("usuarioId") instanceof Number numero)
							|| numero.longValue() <= 0) {
						return OAuth2TokenValidatorResult.failure(new OAuth2Error(
								"invalid_token", "Identidad, audiencia o vigencia invalida", null));
					}
					return OAuth2TokenValidatorResult.success();
				}));
		return decoder;
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName("roles");
		authorities.setAuthorityPrefix("");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http,
			JwtAuthenticationConverter converter) throws Exception {
		return http.csrf(AbstractHttpConfigurer::disable).cors(cors -> { })
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers("/actuator/health", "/actuator/health/**", "/error")
						.permitAll()
						.anyRequest().access((authentication, context) ->
								new AuthorizationDecision(PoliticaAcceso.permite(
										authentication.get(), context.getRequest()))))
				.oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
						jwt.jwtAuthenticationConverter(converter))).build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://localhost:3000}") String origins) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(Arrays.stream(origins.split(","))
				.map(String::trim).toList());
		configuration.setAllowedMethods(List.of("GET", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		configuration.setExposedHeaders(List.of("Content-Disposition"));
		configuration.setAllowCredentials(false);
		configuration.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}
}
