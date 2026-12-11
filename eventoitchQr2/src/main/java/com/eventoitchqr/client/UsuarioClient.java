package com.eventoitchqr.client;
import org.springframework.stereotype.Component;
@Component
public class UsuarioClient {
    private final UsuariosApi api;
    public UsuarioClient(UsuariosApi api) { this.api = api; }
    public Usuario obtener(Long id) { UsuariosApi.Usuario u = api.obtener(id);
        return u == null?null:new Usuario(u.usuarioId(), u.tipoUsuario(), u.estatus());
    }
    public record Usuario(Long id, String tipoUsuario, Boolean activo) {
        public boolean esEstudiante() {
            return "ESTUDIANTE".equals(tipoUsuario) || "ESTUDIANTE_ORGANIZADOR".equals(tipoUsuario);
        }
        public boolean esParticipante() {
            return esEstudiante() || "DOCENTE".equals(tipoUsuario) || "DOCENTE_ORGANIZADOR".equals(tipoUsuario)
                || "GENERAL_INVITADO".equals(tipoUsuario);
        }
    }
}

