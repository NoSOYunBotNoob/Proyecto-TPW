package itch.tpw.seguridad;
import java.util.Set;
import org.springframework.security.core.Authentication;
import jakarta.servlet.http.HttpServletRequest;
/** Denegacion por defecto; identidades de servicio independientes de roles humanos. */
public final class PoliticaAcceso {
 private PoliticaAcceso(){}
 public static boolean permite(String s,Authentication a,HttpServletRequest q){
  if(a==null || !a.isAuthenticated())return false;
  Set<String> r=a.getAuthorities().stream().map(x->x.getAuthority()).collect(java.util.stream.Collectors.toSet());
  String p=q.getRequestURI().substring(q.getContextPath().length()),m=q.getMethod();boolean get=m.equals("GET");
  if(r.stream().anyMatch(x->x.startsWith("SERVICE_")))return servicio(s,r,m,p);
  if(!p.startsWith("/api/"))return false;
  if(p.startsWith("/api/usuarios/internal/") || p.equals("/api/usuarios/admin-base") || p.startsWith("/api/inscripciones/coordinacion/"))return false;
if(r.contains("ROLE_ADMIN"))return true;
  boolean staff=r.contains("ROLE_ORGANIZADOR") || r.contains("ROLE_DOCENTE"),alumno=r.contains("ROLE_ESTUDIANTE"),
   usuario=r.stream().anyMatch(x->Set.of("ROLE_USUARIO","ROLE_ESTUDIANTE","ROLE_DOCENTE","ROLE_INVITADO","ROLE_ORGANIZADOR","ROLE_ADMIN").contains(x));
  return switch(s){
   case "usuarios" -> get && usuario && Set.of("/api/usuarios/me","/api/estudiantes/me","/api/docentes/me").contains(p) ||
    get && staff && (p.startsWith("/api/estudiantes") || p.startsWith("/api/docentes"));
   case "agenda" -> staff || get && usuario && !p.endsWith("/avisos") && !p.endsWith("/evaluaciones-clima") && !p.contains("/qr/");
   case "eventos" -> staff || get && usuario && !p.endsWith("/historial");
case "espacios","categorias" -> get && usuario;
   case "inscripciones" -> staff || alumno && (get || m.equals("POST") && p.matches("/api/inscripciones/?") ||
    m.equals("DELETE") && p.matches("/api/inscripciones/[0-9]+"));
   case "qr" -> staff || alumno && m.equals("POST") && Set.of("/api/qr/validar","/api/qr/escanear").contains(p);
   case "asistencia" -> staff || alumno && get && p.matches("/api/asistencia/evento/[0-9]+/estudiante/[0-9]+(/resumen)?");
   case "constancias" -> staff || alumno && get && (p.matches("/api/constancia/estudiante/[0-9]+") || p.matches("/api/constancia/[0-9]+(/pdf)?"));
   case "clima" -> staff;
   case "notificaciones" -> usuario && (get && p.matches("/api/notificaciones/usuario/[0-9]+(/no-leidas)?") ||
    m.equals("PUT") && p.matches("/api/notificaciones/[0-9]+/leer") || m.equals("DELETE") && p.matches("/api/notificaciones/[0-9]+"));
   default -> false;
  };
 }
 private static boolean tiene(Set<String> r,String... ids){for(String id:ids)if(r.contains("SERVICE_"+id))return true;return false;}
 private static boolean servicio(String s,Set<String> r,String m,String p){
  boolean get=m.equals("GET");
  return switch(s){
   case "usuarios" -> get && ((p.matches("/api/usuarios/internal/[0-9]+") && tiene(r,"AUTH","INSCRIPCIONES","QR","EVENTOS","CONSTANCIAS","NOTIFICACIONES")) ||
    p.equals("/api/usuarios/admin-base") && tiene(r,"AUTH"));
   case "agenda" -> p.startsWith("/interno/agenda/")?tiene(r,"INSCRIPCIONES"):
    get && tiene(r,"INSCRIPCIONES","QR","ASISTENCIA","EVENTOS","CONSTANCIAS") ||
    m.equals("PUT") && p.matches("/api/agenda/evento/[0-9]+/cancelar") && tiene(r,"EVENTOS");
   case "inscripciones" -> p.startsWith("/api/inscripciones/coordinacion/")?tiene(r,"AGENDA"):
    get && tiene(r,"AGENDA","QR","ASISTENCIA","CONSTANCIAS");
   case "qr" -> m.equals("POST") && p.matches("/api/qr/eventos/[0-9]+/generar") && tiene(r,"AGENDA");
   case "eventos" -> get && tiene(r,"AGENDA","INSCRIPCIONES","QR","ASISTENCIA","CONSTANCIAS") ||
    m.equals("PUT") && p.matches("/api/evento/[0-9]+/estado") && tiene(r,"CONSTANCIAS");
   case "espacios" -> get && tiene(r,"AGENDA","INSCRIPCIONES","EVENTOS");
   case "categorias" -> get && tiene(r,"EVENTOS");
   case "asistencia" -> get && (tiene(r,"QR","CONSTANCIAS") || tiene(r,"REPORTES") && p.matches("/api/asistencia(/evento/[0-9]+(/estudiante/[0-9]+)?)?")) || m.equals("POST") && p.matches("/api/asistencia/?") && tiene(r,"QR");
   case "constancias" -> false;
   case "clima" -> (m.equals("POST") && p.equals("/api/clima/evaluaciones") || get && p.matches("/api/clima/evaluaciones/[0-9]+")) && tiene(r,"AGENDA");
   case "notificaciones" -> m.equals("POST") && p.equals("/api/notificaciones/entregas") && tiene(r,"AGENDA","INSCRIPCIONES");
   default -> false;
  };
 }
}




