package com.eventoitch.notificaciones.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

/** Firma, renueva y valida exclusivamente tokens de microservicios; nunca usuarios ni QR. */
@Service
public class TokenInternoService {
    private static final String ISSUER = "eventoitch-interno";
    private static final String AUDIENCE = "eventoitch-servicios";
    private final String serviceName;
    private final Duration ttl;
    private final Duration renewBefore;
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private Jwt cached;

    public TokenInternoService(
            @Value("${seguridad.interna.secreto-base64}") String secret,
            @Value("${spring.application.name}") String serviceName,
            @Value("${seguridad.interna.vigencia-segundos}") long ttlSeconds,
            @Value("${seguridad.interna.renovar-antes-segundos}") long renewSeconds) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("INTERNAL_JWT_SECRET_BASE64 debe ser Base64 valido");
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("INTERNAL_JWT_SECRET_BASE64 requiere al menos 32 bytes aleatorios");
        }
        if (ttlSeconds < 60 || ttlSeconds > 3600 || renewSeconds < 5 || renewSeconds >= ttlSeconds) {
            throw new IllegalStateException("JWT interno: vigencia entre 60 y 3600 segundos; renovacion entre 5 y vigencia - 1");
        }
        this.serviceName = serviceName;
        this.ttl = Duration.ofSeconds(ttlSeconds);
        this.renewBefore = Duration.ofSeconds(renewSeconds);
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> serviceClaims = jwt -> {
            Instant now = Instant.now();
            Instant issued = jwt.getIssuedAt();
            Instant expires = jwt.getExpiresAt();
            boolean valid = jwt.getAudience() != null && jwt.getAudience().contains(AUDIENCE)
                && "service".equals(jwt.getClaimAsString("token_use"))
                && jwt.getSubject() != null && !jwt.getSubject().isBlank()
                && issued != null && expires != null && expires.isAfter(issued)
                && !issued.isAfter(now.plusSeconds(5))
                && !expires.isAfter(issued.plusSeconds(3600));
            return valid ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token interno invalido", null));
        };
        this.decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(Duration.ofSeconds(5)), new JwtIssuerValidator(ISSUER), serviceClaims));
    }

    JwtDecoder decoder() {
        return decoder;
    }

    /** Reutiliza el token en memoria y emite otro antes de expirar, sin llamadas HTTP. */
    public synchronized String obtenerToken() {
        Instant now = Instant.now();
        if (cached == null || !now.plus(renewBefore).isBefore(cached.getExpiresAt())) {
            JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER).subject(serviceName).audience(List.of(AUDIENCE))
                .issuedAt(now).expiresAt(now.plus(ttl)).claim("token_use", "service").build();
            JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
            cached = encoder.encode(JwtEncoderParameters.from(header, claims));
        }
        return cached.getTokenValue();
    }
}
