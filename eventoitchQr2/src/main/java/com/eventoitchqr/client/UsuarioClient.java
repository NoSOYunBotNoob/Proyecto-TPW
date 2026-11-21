package com.eventoitchqr.client;
import org.springframework.stereotype.Component;
@Component
public class UsuarioClient {
 private final UsuariosApi api;
 public UsuarioClient(UsuariosApi api){this.api=api;}
 public Usuario obtener(Long id){var u=api.obtener(id);return u==null?null:new Usuario(u.usuarioId(),u.categoriaUsuario(),u.estatus());}
 public record Usuario(Long id,String rol,Boolean activo){}
}

