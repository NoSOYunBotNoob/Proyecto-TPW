package itch.tpw.client;
import itch.tpw.dto.UsuarioClienteDto;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class UsuarioClient {
 private final UsuariosApi api;
 public UsuarioClienteDto obtenerUsuario(Long id){
  try{
   var u=api.obtener(id);
   if(u==null || !id.equals(u.usuarioId()) || !Boolean.TRUE.equals(u.estatus()) || !("ESTUDIANTE".equals(u.tipoUsuario()) || "ESTUDIANTE_ORGANIZADOR".equals(u.tipoUsuario())))
    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Estudiante activo inexistente");
   if(u.nombre()==null || u.nombre().isBlank() || u.apellidos()==null || u.apellidos().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Nombre de estudiante incompleto");
var dto=new UsuarioClienteDto();dto.setId(u.usuarioId());dto.setNombre(u.nombre());dto.setApellidos(u.apellidos());return dto;
  }catch(feign.FeignException.NotFound ex){throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Estudiante inexistente");}
   catch(feign.FeignException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Usuarios no disponible");}
 }
}


