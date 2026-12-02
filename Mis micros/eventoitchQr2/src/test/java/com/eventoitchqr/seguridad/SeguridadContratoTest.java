package com.eventoitchqr.seguridad;
import java.time.Instant;
import java.util.*;
import java.net.*;
import com.sun.net.httpserver.HttpServer;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.test.context.*;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.test.web.servlet.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
@SpringJUnitConfig(SeguridadContratoTest.Config.class)
@WebAppConfiguration
class SeguridadContratoTest {
 static final RSAKey KEY;
 static final HttpServer JWKS;
 static {
  try{
   KEY=new RSAKeyGenerator(2048).keyID("prueba").generate();
   JWKS=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
   JWKS.createContext("/jwks",x->{byte[] b=new JWKSet(KEY.toPublicJWK()).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    x.getResponseHeaders().set("Content-Type","application/json");x.sendResponseHeaders(200,b.length);x.getResponseBody().write(b);x.close();});
   JWKS.start();
  }catch(Exception e){throw new ExceptionInInitializerError(e);}
 }
 @DynamicPropertySource static void propiedades(DynamicPropertyRegistry r){r.add("jwt.jwk-set-uri",()->"http://127.0.0.1:"+JWKS.getAddress().getPort()+"/jwks");}
 @org.springframework.boot.test.context.TestConfiguration @EnableWebMvc @EnableWebSecurity @Import(SeguridadApi.class)
 static class Config {@Bean Eco eco(){return new Eco();}}
 @RestController static class Eco {@RequestMapping("/api/**")String responder(){return "ok";}}
 @org.springframework.beans.factory.annotation.Autowired WebApplicationContext context;
 MockMvc mvc;
 @BeforeEach void preparar(){mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();}
 @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
 @AfterAll static void cerrar(){JWKS.stop(0);}
 String ruta(){return switch("qr"){
  case "agenda"->"/api/agenda";case "inscripciones"->"/api/inscripciones";case "qr"->"/api/qr";
  case "asistencia"->"/api/asistencia";case "constancias"->"/api/constancia";
  case "notificaciones"->"/api/notificaciones";case "usuarios"->"/api/usuarios";
  case "clima"->"/api/clima/historial";case "eventos"->"/api/evento";case "espacios"->"/api/espacio";default->"/api/categoria";};}
 String token(String issuer,String audience,Instant exp,RSAKey key,String...roles){
  var encoder=new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
  var c=JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience)).subject("alumno").issuedAt(exp.minusSeconds(1000))
   .expiresAt(exp).claim("usuarioId",7L).claim("roles",List.of(roles)).build();
  return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build(),c)).getTokenValue();
 }
 String valido(String...roles){return token("eventoitch-autenticacion","eventoitch-api",Instant.now().plusSeconds(120),KEY,roles);}
 @Test void estudianteEscaneaPeroNoGeneraNiConsultaTokensAjenos()throws Exception{mvc.perform(post(ruta()+"/escanear").header("Authorization","Bearer "+valido("ROLE_ESTUDIANTE"))).andExpect(status().isOk());mvc.perform(post(ruta()+"/validar").header("Authorization","Bearer "+valido("ROLE_ESTUDIANTE"))).andExpect(status().isForbidden());mvc.perform(post(ruta()).header("Authorization","Bearer "+valido("ROLE_ESTUDIANTE"))).andExpect(status().isForbidden());mvc.perform(get(ruta()).header("Authorization","Bearer "+valido("ROLE_ESTUDIANTE"))).andExpect(status().isForbidden());}
 @Test void docenteGeneraQr()throws Exception{mvc.perform(post(ruta()).header("Authorization","Bearer "+valido("ROLE_DOCENTE"))).andExpect(status().isOk());}
 @Test void anonimo401()throws Exception{mvc.perform(get(ruta())).andExpect(status().isUnauthorized());}
 @Test void adminValido200()throws Exception{mvc.perform(get(ruta()).header("Authorization","Bearer "+valido("ROLE_ADMIN"))).andExpect(status().isOk());}
 @Test void tokenAlterado401()throws Exception{mvc.perform(get(ruta()).header("Authorization","Bearer "+valido("ROLE_ADMIN")+"x")).andExpect(status().isUnauthorized());}
 @Test void emisorIncorrecto401()throws Exception{mvc.perform(get(ruta()).header("Authorization","Bearer "+token("intruso","eventoitch-api",Instant.now().plusSeconds(120),KEY,"ROLE_ADMIN"))).andExpect(status().isUnauthorized());}
 @Test void audienciaIncorrecta401()throws Exception{mvc.perform(get(ruta()).header("Authorization","Bearer "+token("eventoitch-autenticacion","otra-api",Instant.now().plusSeconds(120),KEY,"ROLE_ADMIN"))).andExpect(status().isUnauthorized());}
 @Test void vencido401()throws Exception{mvc.perform(get(ruta()).header("Authorization","Bearer "+token("eventoitch-autenticacion","eventoitch-api",Instant.now().minusSeconds(180),KEY,"ROLE_ADMIN"))).andExpect(status().isUnauthorized());}
 @Test void firmaAjena401()throws Exception{var otra=new RSAKeyGenerator(2048).keyID("prueba").generate();mvc.perform(get(ruta()).header("Authorization","Bearer "+token("eventoitch-autenticacion","eventoitch-api",Instant.now().plusSeconds(120),otra,"ROLE_ADMIN"))).andExpect(status().isUnauthorized());}
 @Test void rolDesconocidoNoAdministra()throws Exception{mvc.perform(post(ruta()).header("Authorization","Bearer "+valido("ROLE_NO_EXISTE"))).andExpect(status().isForbidden());}
 @Test void corsReact()throws Exception{mvc.perform(options(ruta()).header("Origin","http://localhost:5173").header("Access-Control-Request-Method","GET").header("Access-Control-Request-Headers","authorization")).andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"));}
 @Test void origenAjenoRechazado()throws Exception{mvc.perform(options(ruta()).header("Origin","https://intruso.invalid").header("Access-Control-Request-Method","GET")).andExpect(status().isForbidden());}
 @Test void propiedadImpideSuplantarAlumno(){
  var jwt=Jwt.withTokenValue("prueba").header("alg","RS256").subject("alumno").claim("usuarioId",7L).build();
  SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,List.of(new SimpleGrantedAuthority("ROLE_ESTUDIANTE"))));
  assertDoesNotThrow(()->Acceso.propio(7L));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->Acceso.propio(8L));
 }
 @Test void servicioNoPuedeConvertirseEnAdministrador()throws Exception{
  mvc.perform(post(ruta()).header("Authorization","Bearer "+valido("SERVICE_NO_EXISTE","ROLE_ADMIN"))).andExpect(status().isForbidden());
 }
}



