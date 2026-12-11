package com.eventoitch.client;
import org.springframework.stereotype.Component;
@Component
public class UsuarioClient {
    private final UsuariosApi api;
    public UsuarioClient(UsuariosApi api) { this.api = api; }
    public Usuario obtener(Long id) { var u = api.obtener(id);
        return u == null?null:new Usuario(u.usuarioId(), u.tipoUsuario(), u.estatus());
    }
    public String obtenerNombre(Long id) {
        var u = api.obtener(id);
        if (u == null)return null;
        String completo = java.util.stream.Stream.of(u.nombre(), u.apellidos())
            .filter(java.util.Objects::nonNull)
            .map(String::trim)
            .filter(s->!s.isEmpty())
            .collect(java.util.stream.Collectors.joining(" "));
        return completo.isEmpty()?null:completo;
    }
    public record Usuario(Long id, String tipoUsuario, Boolean activo) {
        public boolean esEstudiante() {
            return "ESTUDIANTE".equals(tipoUsuario) || "ESTUDIANTE_ORGANIZADOR".equals(tipoUsuario);
        }
    }
}

