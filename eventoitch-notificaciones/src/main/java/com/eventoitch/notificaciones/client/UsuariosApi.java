package com.eventoitch.notificaciones.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="eventoitch-usuarios",contextId="usuariosInternos",url="${USUARIOS_URL:http://localhost:7071}")
public interface UsuariosApi {
 @GetMapping("/api/usuarios/internal/{id}") Usuario obtener(@PathVariable("id")Long id);
 @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown=true)
 record Usuario(Long usuarioId,String nombre,String apellidos,String email,Boolean estatus,String categoriaUsuario){}
}



