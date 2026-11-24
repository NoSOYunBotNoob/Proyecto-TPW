package com.eventoitch.notificaciones.seguridad;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.AccessDeniedException;
public final class Acceso {
 private Acceso(){}
 public static boolean personal(){
  var a=SecurityContextHolder.getContext().getAuthentication();
  return a!=null && a.getAuthorities().stream().anyMatch(x->x.getAuthority().startsWith("SERVICE_") ||
   java.util.Set.of("ROLE_ADMIN","ROLE_ORGANIZADOR","ROLE_DOCENTE").contains(x.getAuthority()));
 }
 public static Long usuarioId(){
  var a=SecurityContextHolder.getContext().getAuthentication();
  if(a==null || !(a.getPrincipal() instanceof Jwt j) || !(j.getClaim("usuarioId") instanceof Number n) || n.longValue()<=0)
   throw new AccessDeniedException("Se requiere identidad de usuario");
  return n.longValue();
 }
 public static void propioEstricto(Long id){
  var a=SecurityContextHolder.getContext().getAuthentication();
  boolean admin=a!=null && a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ADMIN"));
  if(!admin && !java.util.Objects.equals(usuarioId(),id))throw new AccessDeniedException("El recurso pertenece a otro usuario");
 }
 public static void propio(Long id){
  if(!personal() && !java.util.Objects.equals(usuarioId(),id))throw new AccessDeniedException("El recurso pertenece a otro usuario");
 }
}



