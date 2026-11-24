package com.eventoitch.notificaciones.seguridad;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.springframework.util.*;
@Component
public class TokenServicio {
 private final String url,id,secreto;private final RestTemplate http;
 private Respuesta cache;private Instant vence=Instant.EPOCH;
 public TokenServicio(@Value("${auth.service-token-url:http://eventoitch-autenticacion/api/autenticaciones/servicios/token}")String url,
  @Value("${auth.client-id:notificaciones}")String id,@Value("${auth.client-secret:}")String secreto,
  @Qualifier("discoveryHttp")RestTemplate discovery){
  this.url=url;this.id=id;this.secreto=secreto;http=url.startsWith("http://eventoitch-autenticacion/")?discovery:SeguridadApi.directHttp();
 }
 public synchronized String obtener(){
  if(cache!=null && Instant.now().isBefore(vence.minusSeconds(10)))return cache.access_token();
  if(secreto.isBlank())throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Falta AUTH_CLIENT_SECRET para el servicio "+id+"; el token del usuario no sustituye esta credencial");
  var h=new HttpHeaders();h.setBasicAuth(id,secreto);h.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
  var f=new LinkedMultiValueMap<String,String>();f.add("grant_type","client_credentials");
    Respuesta r;
  try {r=http.postForObject(url,new HttpEntity<>(f,h),Respuesta.class);}
  catch(org.springframework.web.client.HttpClientErrorException ex){throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
    "Autenticacion rechazo la identidad de "+id+"; comprobar AUTH_CLIENT_SECRET y AUTH_"+id.toUpperCase(java.util.Locale.ROOT)+"_SECRET en Autenticacion");}
  catch(org.springframework.web.client.RestClientException ex){throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No se pudo contactar Autenticacion para "+id+"; comprobar AUTH_BASE_URL y el registro Eureka");}
  if(r==null || r.access_token()==null || !"Bearer".equals(r.token_type()) || r.expires_in()<15)
   throw new IllegalStateException("Respuesta de Autenticacion incompatible");
  cache=r;vence=Instant.now().plusSeconds(r.expires_in());return r.access_token();
 }
 public record Respuesta(String access_token,String token_type,long expires_in){}
}



