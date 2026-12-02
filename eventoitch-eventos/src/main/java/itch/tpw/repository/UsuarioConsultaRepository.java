package itch.tpw.repository;
import itch.tpw.client.UsuarioClient;
import itch.tpw.client.PermisosUsuarioClient;
import org.springframework.stereotype.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
@Repository @RequiredArgsConstructor
public class UsuarioConsultaRepository {
 private final UsuarioClient usuarios;
 private final PermisosUsuarioClient permisos;
 public boolean existeOrganizadorActivo(Long id){
  try{
   var u=usuarios.getUsuarioById(id);
   if(u==null || !id.equals(u.getUsuarioId()) || !Boolean.TRUE.equals(u.getEstatus()))return false;
   // El JWT ya contiene los roles del solicitante. Para otro organizador siguen siendo datos remotos.
   var autenticacion=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
   if(autenticacion!=null && autenticacion.isAuthenticated()
      && autenticacion.getPrincipal() instanceof org.springframework.security.oauth2.jwt.Jwt jwt
      && jwt.getClaim("usuarioId") instanceof Number usuarioId && id.longValue()==usuarioId.longValue()){
    return autenticacion.getAuthorities().stream().anyMatch(r->
     java.util.Set.of("ROLE_ORGANIZADOR","ROLE_DOCENTE","ROLE_ADMIN").contains(r.getAuthority()));
   }
   var p=permisos.obtener(id);
   return p!=null && id.equals(p.usuarioId()) && p.roles()!=null && p.roles().stream().anyMatch(r->
    java.util.Set.of("ROLE_ORGANIZADOR","ROLE_DOCENTE","ROLE_ADMIN").contains(r));
  }catch(feign.FeignException.NotFound ex){return false;}
   catch(feign.FeignException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Usuarios o Autenticacion no disponible");}
 }
}
