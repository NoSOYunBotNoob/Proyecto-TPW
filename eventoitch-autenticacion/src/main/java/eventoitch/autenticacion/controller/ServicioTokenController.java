package eventoitch.autenticacion.controller;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import eventoitch.autenticacion.security.JwtService;
@RestController
public class ServicioTokenController {
 private final Environment env;private final JwtService jwt;
 public ServicioTokenController(Environment env,JwtService jwt){this.env=env;this.jwt=jwt;}
 @PostMapping(value="/api/autenticaciones/servicios/token",consumes=MediaType.APPLICATION_FORM_URLENCODED_VALUE)
 public ResponseEntity<Map<String,Object>> token(@RequestHeader(value="Authorization",required=false)String auth,
    @RequestParam("grant_type")String grant){
  if(!"client_credentials".equals(grant))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"grant_type invalido");
  String decoded="";
  try{if(auth!=null && auth.startsWith("Basic "))decoded=new String(Base64.getDecoder().decode(auth.substring(6)),StandardCharsets.UTF_8);}
  catch(IllegalArgumentException ignored){}
  int sep=decoded.indexOf(':');String id=sep<0?"":decoded.substring(0,sep),secret=sep<0?"":decoded.substring(sep+1);
  Set<String> ids=Set.of("agenda","inscripciones","qr","eventos","espacios","categorias","asistencia","constancias","clima","notificaciones","usuarios","reportes");
  String configured=ids.contains(id)?env.getProperty("auth.services."+id+".secret",""):"";
  if(configured.length()<32 || !MessageDigest.isEqual(configured.getBytes(StandardCharsets.UTF_8),secret.getBytes(StandardCharsets.UTF_8)))
   throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Credenciales de servicio invalidas");
  long ttl=120;
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("Pragma","no-cache").body(
   Map.of("access_token",jwt.generarTokenServicio(id,"SERVICE_"+id.toUpperCase(Locale.ROOT),ttl),"token_type","Bearer","expires_in",ttl));
 }
}

