package eventoitch.usuarios.security;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(SecurityConfigTest.Config.class)
@WebAppConfiguration
class SecurityConfigTest {
    private static final String SECRET = "credencial-ficticia-para-pruebas-123456789";
    private static final String ROUTE = "/api/usuarios";
    private static final RSAKey KEY;
    private static final Path PUBLIC_KEY;
    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("prueba").generate();
            PUBLIC_KEY = Path.of("target/test-keys/security-public.pem").toAbsolutePath();
            Files.createDirectories(PUBLIC_KEY.getParent());
            Files.writeString(PUBLIC_KEY, "-----BEGIN PUBLIC KEY-----\n"
                    + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(KEY.toRSAPublicKey().getEncoded())
                    + "\n-----END PUBLIC KEY-----\n");
        } catch (Exception exception) { throw new ExceptionInInitializerError(exception); }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-location", () -> PUBLIC_KEY.toUri().toString());
        registry.add("SERVICE_AUTH_SECRET", () -> SECRET);
        registry.add("SERVICE_CONSTANCIAS_SECRET", () -> SECRET);
        registry.add("SERVICE_EVENTOS_SECRET", () -> SECRET);
        registry.add("SERVICE_INSCRIPCIONES_SECRET", () -> SECRET);
        registry.add("SERVICE_NOTIFICACIONES_SECRET", () -> SECRET);
        registry.add("SERVICE_QR_SECRET", () -> SECRET);
        registry.add("SERVICE_REPORTES_SECRET", () -> SECRET);
        
    }

    @org.springframework.boot.test.context.TestConfiguration
    @EnableWebMvc
    @Import({SecurityConfig.class})
    static class Config {
        @Bean Echo echo() { return new Echo(); }
        
    }

    @RestController
    static class Echo {
        @RequestMapping({"/api/**", "/interno/**"}) String respond() { return "ok"; }
    }

    @Autowired WebApplicationContext context;
    @Autowired JwtDecoder decoder;
    MockMvc mvc;
    @BeforeEach void prepare() {
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity()).build();
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    String token(String issuer, String audience, Instant expiration, RSAKey key, String... roles) {
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        var claims = JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience)).subject("alumno")
                .issuedAt(expiration.minusSeconds(1000)).expiresAt(expiration)
                .claim("usuarioId", 7L).claim("roles", List.of(roles)).build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build(), claims)).getTokenValue();
    }
    String valid(String... roles) {
        return token("eventoitch-autenticacion", "eventoitch-api", Instant.now().plusSeconds(120), KEY, roles);
    }
    String basic(String id, String secret) {
        return "Basic " + Base64.getEncoder().encodeToString((id + ":" + secret).getBytes(StandardCharsets.UTF_8));
    }

    @Test void anonymousIsUnauthorized() throws Exception {
        mvc.perform(get(ROUTE)).andExpect(status().isUnauthorized());
    }
    @Test void validAdminIsAccepted() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + valid("ROLE_ADMIN"))).andExpect(status().isOk());
    }
    @Test void alteredTokenIsRejected() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + valid("ROLE_ADMIN") + "x")).andExpect(status().isUnauthorized());
    }
    @Test void wrongIssuerIsRejected() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + token("intruso", "eventoitch-api",
                Instant.now().plusSeconds(120), KEY, "ROLE_ADMIN"))).andExpect(status().isUnauthorized());
    }
    @Test void wrongAudienceIsRejected() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + token("eventoitch-autenticacion", "otra-api",
                Instant.now().plusSeconds(120), KEY, "ROLE_ADMIN"))).andExpect(status().isUnauthorized());
    }
    @Test void expiredTokenIsRejected() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + token("eventoitch-autenticacion", "eventoitch-api",
                Instant.now().minusSeconds(180), KEY, "ROLE_ADMIN"))).andExpect(status().isUnauthorized());
    }
    @Test void foreignSignatureIsRejected() throws Exception {
        var other = new RSAKeyGenerator(2048).keyID("prueba").generate();
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + token("eventoitch-autenticacion", "eventoitch-api",
                Instant.now().plusSeconds(120), other, "ROLE_ADMIN"))).andExpect(status().isUnauthorized());
    }
    @Test void missingIdentityOrExpirationIsRejected() {
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(KEY)));
        var claims = JwtClaimsSet.builder().issuer("eventoitch-autenticacion").audience(List.of("eventoitch-api"))
                .subject("intruso").issuedAt(Instant.now()).claim("roles", List.of("ROLE_ADMIN")).build();
        var value = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims));
        assertThrows(JwtValidationException.class, () -> decoder.decode(value.getTokenValue()));
    }
    @Test void serviceAuthoritiesCannotBeSuppliedByJwt() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + valid("SERVICE_AGENDA", "ROLE_ADMIN")))
                .andExpect(status().isUnauthorized());
    }
    @Test void unknownRoleIsForbidden() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", "Bearer " + valid("ROLE_DESCONOCIDO"))).andExpect(status().isForbidden());
    }
    @Test void unknownRouteAndHttpMethodAreDeniedEvenForAdmin() throws Exception {
        mvc.perform(get("/api/no-declarado").header("Authorization", "Bearer " + valid("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(patch(ROUTE).header("Authorization", "Bearer " + valid("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }
    @Test void configuredBrowserOriginIsAllowed() throws Exception {
        mvc.perform(options(ROUTE).header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
    @Test void foreignBrowserOriginIsRejected() throws Exception {
        mvc.perform(options(ROUTE).header("Origin", "https://intruso.invalid")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isForbidden());
    }
    @Test void decoderCanBeRecreatedFromLocalKeyWithoutAuthenticationService() throws Exception {
        var restarted = new SecurityConfig().jwtDecoder(PUBLIC_KEY.toUri().toString(), "eventoitch-autenticacion", "eventoitch-api");
        assertEquals(7L, ((Number) restarted.decode(valid("ROLE_ESTUDIANTE")).getClaim("usuarioId")).longValue());
    }
    @Test void remoteKeyLocationsAreNotAccepted() {
        assertThrows(IllegalArgumentException.class, () -> new SecurityConfig().jwtDecoder(
                "http://127.0.0.1:1/public.pem", "eventoitch-autenticacion", "eventoitch-api"));
    }
    @Test void bundledPublicKeyIsReadable() throws Exception {
        assertNotNull(new SecurityConfig().jwtDecoder("classpath:keys/public.pem", "eventoitch-autenticacion", "eventoitch-api"));
    }
    @Test void outgoingCallsUseOnlyOwnSecretAndNeverRequestServiceTokens() {
        var request = new RequestTemplate();
        request.header("Authorization", "Bearer usuario-no-se-reenvia");
        new SecurityConfig().serviceCredentials(SECRET).apply(request);
        assertEquals(List.of(basic("usuarios", SECRET)), List.copyOf(request.headers().get("Authorization")));
    }
    @Test void absentOutgoingSecretFailsClosed() {
        var error = assertThrows(ResponseStatusException.class,
                () -> new SecurityConfig().serviceCredentials("").apply(new RequestTemplate()));
        assertEquals(503, error.getStatusCode().value());
    }
    @Test void ownResourcesCannotBeReadAsAnotherStudent() {
        var jwt = Jwt.withTokenValue("prueba").header("alg", "RS256").subject("alumno").claim("usuarioId", 7L).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_ESTUDIANTE"))));
        assertDoesNotThrow(() -> SecurityConfig.propio(7L));
        assertThrows(AccessDeniedException.class, () -> SecurityConfig.propio(8L));
    }
    @Test void strictOwnershipAppliesToStaffToo() {
        var jwt = Jwt.withTokenValue("prueba").header("alg", "RS256").subject("docente").claim("usuarioId", 7L).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_DOCENTE"))));
        assertThrows(AccessDeniedException.class, () -> SecurityConfig.propioEstricto(8L));
    }
    @Test void unknownServiceIsUnauthorized() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", basic("desconocido", SECRET))).andExpect(status().isUnauthorized());
    }
    @Test void correctServiceSecretIsAcceptedWithoutAuthenticationService() throws Exception {
        mvc.perform(request(org.springframework.http.HttpMethod.GET, "/api/usuarios/admin-base")
                .header("Authorization", basic("auth", SECRET))).andExpect(status().isOk());
    }
    @Test void wrongServiceSecretIsRejected() throws Exception {
        mvc.perform(get(ROUTE).header("Authorization", basic("auth", "incorrecto")))
                .andExpect(status().isUnauthorized());
    }
    @Test void serviceSecretCannotAdministerUserRoutes() throws Exception {
        mvc.perform(post("/api/usuarios").header("Authorization", basic("auth", SECRET)))
                .andExpect(status().isForbidden());
    }
    @Test void userAdminCannotReadInternalUserContract() throws Exception {
        mvc.perform(get("/api/usuarios/internal/7").header("Authorization", "Bearer " + valid("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }
    @Test void regularUserCanReadOwnProfile() throws Exception {
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + valid("ROLE_USUARIO")))
                .andExpect(status().isOk());
    }
}