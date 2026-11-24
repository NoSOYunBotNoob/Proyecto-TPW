package com.eventoitchqr.seguridad;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
@Configuration
@EnableMethodSecurity
public class SeguridadApi {
 @Bean @LoadBalanced RestTemplate discoveryHttp(){return directHttp();}
 static RestTemplate directHttp(){
  var f=new org.springframework.http.client.JdkClientHttpRequestFactory(java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(3)).build());
  f.setReadTimeout(java.time.Duration.ofSeconds(5));return new RestTemplate(f);
 }
 @Bean JwtDecoder jwtDecoder(@Value("${jwt.jwk-set-uri:http://eventoitch-autenticacion/.well-known/jwks.json}")String uri,
   @Value("${jwt.issuer:eventoitch-autenticacion}")String issuer,@Value("${jwt.audience:eventoitch-api}")String audience,
   @org.springframework.beans.factory.annotation.Qualifier("discoveryHttp")RestTemplate http){
  var d=NimbusJwtDecoder.withJwkSetUri(uri).restOperations(uri.startsWith("http://eventoitch-autenticacion/")?http:directHttp()).jwsAlgorithm(SignatureAlgorithm.RS256).build();
  d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),j->{
   if(!j.getAudience().contains(audience) || j.getExpiresAt()==null || j.getIssuedAt()==null)return error();
   if("service".equals(j.getClaimAsString("tipo"))){
    if(j.getSubject()==null || j.getClaim("usuarioId")!=null)return error();
   }else if(!(j.getClaim("usuarioId") instanceof Number n) || n.longValue()<=0)return error();
   return OAuth2TokenValidatorResult.success();
  }));return d;
 }
 private static OAuth2TokenValidatorResult error(){return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","Identidad, audiencia o vigencia invalida",null));}
 @Bean JwtAuthenticationConverter jwtAuthenticationConverter(){
  var r=new JwtGrantedAuthoritiesConverter();r.setAuthoritiesClaimName("roles");r.setAuthorityPrefix("");
  var c=new JwtAuthenticationConverter();c.setJwtGrantedAuthoritiesConverter(r);return c;
 }
 @Bean SecurityFilterChain securityFilterChain(HttpSecurity h,JwtAuthenticationConverter c)throws Exception{
  return h.csrf(AbstractHttpConfigurer::disable).cors(x->{})
   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/escanear.html","/escanear.js").permitAll().requestMatchers("/actuator/health","/actuator/health/**","/error").permitAll()
    .anyRequest().access((auth,ctx)->new org.springframework.security.authorization.AuthorizationDecision(
     PoliticaAcceso.permite("qr",auth.get(),ctx.getRequest()))))
   .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(c))).build();
 }
 @Bean CorsConfigurationSource corsConfigurationSource(@Value("${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://localhost:3000}")String origins){
  var c=new CorsConfiguration();c.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).toList());
  c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
  c.setAllowedHeaders(List.of("Authorization","Content-Type","Idempotency-Key"));c.setExposedHeaders(List.of("Location","Content-Disposition"));
  c.setAllowCredentials(false);c.setMaxAge(3600L);
  var s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;
 }
}



