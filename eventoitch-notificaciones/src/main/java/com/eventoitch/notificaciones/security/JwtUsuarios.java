package com.eventoitch.notificaciones.security;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class JwtUsuarios {
    public static final String ISSUER="eventoitch-autenticacion";
    public static final String AUDIENCE="eventoitch-usuarios-api";
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final Duration duracion;
    private final ZoneId zona;
    private final SesionesUsuario sesiones;
    public JwtUsuarios(@Value("${seguridad.usuarios.secreto-base64}") String secret,
            @Value("${seguridad.usuarios.duracion}") String textoDuracion,
            @Value("${app.zona-horaria}") String zona, SesionesUsuario sesiones,
            @Value("${seguridad.interna.secreto-base64}") String interno) {
        byte[] bytes;
        try { bytes=Base64.getDecoder().decode(secret); }
        catch(IllegalArgumentException ex) { throw new IllegalStateException("USER_JWT_SECRET_BASE64 debe ser Base64 valido"); }
        if(bytes.length<32 || java.security.MessageDigest.isEqual(bytes,Base64.getDecoder().decode(interno)))
            throw new IllegalStateException("JWT de usuarios requiere clave propia de al menos 32 bytes");
        Duration duracion;
        try {
            String value=textoDuracion.trim().toUpperCase(java.util.Locale.ROOT);
            duracion=Duration.parse(value.startsWith("P")?value:"PT"+value);
        }catch(java.time.format.DateTimeParseException ex){throw new IllegalStateException("USER_JWT_DURATION debe indicar unidad, por ejemplo 30m, 1h o 1800s");}
        if(duracion.getNano()!=0 || duracion.compareTo(Duration.ofMinutes(1))<0 || duracion.compareTo(Duration.ofHours(24))>0)
            throw new IllegalStateException("USER_JWT_DURATION debe estar entre 1m y 24h");
        this.duracion=duracion;this.zona=ZoneId.of(zona);this.sesiones=sesiones;
        var key=new SecretKeySpec(bytes,"HmacSHA256");
        encoder=new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> claims=jwt->{
            try {
                List<String> roles=jwt.getClaimAsStringList("roles");
                Boolean aprobada=jwt.getClaimAsBoolean("aprobada");
                String tipo=jwt.getClaimAsString("tipoUsuario");
                Object id=jwt.getClaim("usuarioId");
                Instant iat=jwt.getIssuedAt(), exp=jwt.getExpiresAt();
                boolean valid="user".equals(jwt.getClaimAsString("token_use"))
                    && jwt.getAudience()!=null && jwt.getAudience().contains(AUDIENCE)
                    && jwt.getSubject()!=null && !jwt.getSubject().isBlank()
                    && id instanceof Number n && n.longValue()>0 && ((Number)id).doubleValue()==((Number)id).longValue()
                    && jwt.getId()!=null && jwt.getId().matches("[a-fA-F0-9-]{36}")
                    && roles!=null && aprobada!=null && roles.size()==new HashSet<>(roles).size()
                    && new HashSet<>(roles).equals(new HashSet<>(RolesUsuario.paraTipo(tipo,aprobada)))
                    && iat!=null && exp!=null && exp.isAfter(iat) && !iat.isAfter(Instant.now().plusSeconds(5))
                    && !exp.isAfter(iat.plus(Duration.ofHours(24)));
                if(valid && sesiones.vigente(jwt.getId(),((Number)id).longValue(),Instant.now(),aprobada,roles)) return OAuth2TokenValidatorResult.success();
            } catch(IllegalArgumentException ex) { /* Claim incompatible: rechazar, nunca inferir identidad. */ }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","Sesion de usuario invalida o revocada",null));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(Duration.ofSeconds(5)),new JwtIssuerValidator(ISSUER),claims));
    }
    public Jwt validar(String token) { return decoder.decode(token); }
    public Jwt emitir(String username,Long usuarioId,String tipo,boolean aprobada,List<String> roles) {
        Instant ahora=Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        var claims=JwtClaimsSet.builder().issuer(ISSUER).audience(List.of(AUDIENCE)).subject(username)
            .id(UUID.randomUUID().toString()).issuedAt(ahora).expiresAt(ahora.plus(duracion))
            .claim("usuarioId",usuarioId).claim("tipoUsuario",tipo).claim("aprobada",aprobada)
            .claim("roles",roles).claim("token_use","user").build();
        Jwt jwt=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(),claims));
        sesiones.registrar(jwt.getId(),usuarioId,jwt.getExpiresAt());
        return jwt;
    }
    public ZoneId zona() { return zona; }
}
