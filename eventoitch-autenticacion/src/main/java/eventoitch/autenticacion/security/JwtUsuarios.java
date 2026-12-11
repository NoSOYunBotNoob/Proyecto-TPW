package eventoitch.autenticacion.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import java.time.ZoneId;
import java.util.UUID;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Valida criptografia y claims; no consulta sesiones, HTTP o persistencia. */
@Component
public class JwtUsuarios {
    public static final String ISSUER = "eventoitch-autenticacion";
    public static final String AUDIENCE = "eventoitch-usuarios-api";
    private final NimbusJwtDecoder decoder;
    private final JwtEncoder encoder;
    private final Duration duracion;
    private final ZoneId zona;

    public JwtUsuarios(@Value("${seguridad.usuarios.secreto-base64}") String secret,
            @Value("${seguridad.interna.secreto-base64}") String interno,
            @Value("${seguridad.usuarios.duracion}") String textoDuracion,
            @Value("${app.zona-horaria}") String zona) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("USER_JWT_SECRET_BASE64 debe ser Base64 valido");
        }
        if (bytes.length < 32 || java.security.MessageDigest.isEqual(bytes, Base64.getDecoder().decode(interno))) {
            throw new IllegalStateException("JWT de usuarios requiere clave propia de al menos 32 bytes");
        }
        SecretKeySpec key = new SecretKeySpec(bytes, "HmacSHA256");
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.zona = ZoneId.of(zona);
        try {
            String value = textoDuracion.trim().toUpperCase(java.util.Locale.ROOT);
            this.duracion = Duration.parse(value.startsWith("P") ? value : "PT" + value);
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalStateException("USER_JWT_DURATION debe indicar unidad, por ejemplo 30m");
        }
        if (duracion.getNano() != 0 || duracion.compareTo(Duration.ofMinutes(1)) < 0
                || duracion.compareTo(Duration.ofHours(24)) > 0) {
            throw new IllegalStateException("USER_JWT_DURATION debe estar entre 1m y 24h");
        }
        OAuth2TokenValidator<Jwt> claims = token -> datosValidos(token)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Claims de usuario invalidos", null));
        this.decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ofSeconds(5)), new JwtIssuerValidator(ISSUER), claims));
    }

    private static boolean datosValidos(Jwt token) {
        try {
            Object id = token.getClaim("usuarioId");
            List<String> roles = token.getClaimAsStringList("roles");
            Instant emitido = token.getIssuedAt();
            Instant expira = token.getExpiresAt();
            String tipo = token.getClaimAsString("tipoUsuario");
            return "user".equals(token.getClaimAsString("token_use"))
                    && token.getAudience() != null && token.getAudience().contains(AUDIENCE)
                    && token.getSubject() != null && !token.getSubject().isBlank()
                    && id instanceof Number numero && numero.longValue() > 0
                    && numero.doubleValue() == numero.longValue()
                    && token.getId() != null && token.getId().matches("[a-fA-F0-9-]{36}")
                    && roles != null && roles.contains("ROLE_USUARIO")
                    && roles.stream().allMatch(rol -> rol != null && rol.startsWith("ROLE_"))
                    && roles.size() == new HashSet<>(roles).size()
                    && token.getClaimAsBoolean("aprobada") != null
                    && token.getClaimAsBoolean("organizadorAprobado") != null
                    && tipo != null && List.of("ESTUDIANTE", "ESTUDIANTE_ORGANIZADOR", "DOCENTE",
                            "DOCENTE_ORGANIZADOR", "GENERAL_INVITADO", "ADMINISTRADOR").contains(tipo)
                    && emitido != null && expira != null && expira.isAfter(emitido)
                    && !emitido.isAfter(Instant.now().plusSeconds(5))
                    && !expira.isAfter(emitido.plus(Duration.ofHours(24)));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public Jwt validar(String token) {
        return decoder.decode(token);
    }

    public Jwt emitir(String username, Long usuarioId, String tipo, boolean aprobada,
            boolean organizadorAprobado, List<String> roles) {
        Instant ahora = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER).audience(List.of(AUDIENCE)).subject(username)
                .id(UUID.randomUUID().toString()).issuedAt(ahora).expiresAt(ahora.plus(duracion))
                .claim("usuarioId", usuarioId).claim("tipoUsuario", tipo).claim("aprobada", aprobada)
                .claim("organizadorAprobado", organizadorAprobado)
                .claim("roles", roles).claim("token_use", "user").build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims));
    }

    public ZoneId zona() {
        return zona;
    }
}
