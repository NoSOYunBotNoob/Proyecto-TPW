package com.eventoitch.notificaciones.seguridad;
import org.springframework.context.annotation.*;
import feign.RequestInterceptor;
@Configuration
public class AutenticacionClientes {
 @Bean RequestInterceptor identidadServicio(TokenServicio t){
  return r->{r.removeHeader("Authorization");r.header("Authorization","Bearer "+t.obtener());};
 }
}


