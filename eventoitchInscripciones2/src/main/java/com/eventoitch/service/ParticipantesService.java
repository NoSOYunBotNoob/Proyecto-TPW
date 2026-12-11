package com.eventoitch.service;

import com.eventoitch.client.AutenticacionApi;
import com.eventoitch.client.UsuarioClient;
import com.eventoitch.exception.ApiException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ParticipantesService {
    private final AutenticacionApi autenticacion;
    private final UsuarioClient usuarios;

    /** Consulta el estado actual, tambien cuando quien aprueba es otra persona. */
    public void validarElegible(Long usuarioId) {
        try {
            UsuarioClient.Usuario usuario = usuarios.obtener(usuarioId);
            AutenticacionApi.EstadoCuenta cuenta = autenticacion.estadoCuenta(usuarioId);
            if (usuario == null || !usuarioId.equals(usuario.id()) || usuario.activo() == null
                    || usuario.tipoUsuario() == null || cuenta == null || !usuarioId.equals(cuenta.usuarioId())
                    || cuenta.roles() == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Estado de participante incompleto");
            }
            boolean perfil = "DOCENTE".equals(usuario.tipoUsuario()) && cuenta.roles().contains("ROLE_DOCENTE")
                    || "GENERAL_INVITADO".equals(usuario.tipoUsuario()) && cuenta.roles().contains("ROLE_GENERAL_INVITADO");
            if (!usuario.activo() || !cuenta.aprobada() || !perfil
                    || !cuenta.roles().contains("ROLE_USUARIO")
                    || cuenta.roles().contains("ROLE_ORGANIZADOR") || cuenta.roles().contains("ROLE_ADMINISTRADOR")) {
                throw new ApiException(HttpStatus.FORBIDDEN,
                        "Se requiere cuenta aprobada y activa de docente o invitado sin rol organizador ni administrador");
            }
        } catch (FeignException ex) {
            if (ex.status() == 404) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Participante o cuenta inexistente");
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar la elegibilidad actual");
        }
    }
}
