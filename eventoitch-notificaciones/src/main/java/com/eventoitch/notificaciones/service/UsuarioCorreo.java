package com.eventoitch.notificaciones.service;
import com.eventoitch.notificaciones.client.UsuariosApi;
import jakarta.validation.Validator;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Component
public class UsuarioCorreo {
 private final UsuariosApi api;private final Validator validator;
 public UsuarioCorreo(UsuariosApi api,Validator validator){this.api=api;this.validator=validator;}
 private record Direccion(@NotBlank @Email String valor){}
 public String obtener(Long id){
  try{
   var u=api.obtener(id);
   if(u==null || !id.equals(u.usuarioId()) || !Boolean.TRUE.equals(u.estatus()) || !validator.validate(new Direccion(u.email())).isEmpty())
    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Usuario sin correo valido");
   return u.email();
  }catch(feign.FeignException.NotFound ex){throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Usuario inexistente");}
   catch(feign.FeignException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Usuarios no disponible");}
 }
}

