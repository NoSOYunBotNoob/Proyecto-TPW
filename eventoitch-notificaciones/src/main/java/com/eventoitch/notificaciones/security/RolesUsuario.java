package com.eventoitch.notificaciones.security;

import java.util.List;
import java.util.Set;

/** Catalogo cerrado. La relacion M:N no permite mezclar identidades incompatibles. */
public final class RolesUsuario {
    private RolesUsuario() {}
    public static final Set<String> CATALOGO = Set.of("ROLE_USUARIO", "ROLE_ADMINISTRADOR",
        "ROLE_ESTUDIANTE", "ROLE_ESTUDIANTE_ORGANIZADOR", "ROLE_DOCENTE",
        "ROLE_DOCENTE_ORGANIZADOR", "ROLE_GENERAL_INVITADO");

    public static List<String> paraTipo(String tipo, boolean aprobada) {
        List<String> especificos = switch (tipo == null ? "" : tipo) {
            case "ESTUDIANTE" -> List.of("ROLE_USUARIO", "ROLE_ESTUDIANTE");
            case "ESTUDIANTE_ORGANIZADOR" -> List.of("ROLE_USUARIO", "ROLE_ESTUDIANTE", "ROLE_ESTUDIANTE_ORGANIZADOR");
            case "DOCENTE" -> List.of("ROLE_USUARIO", "ROLE_DOCENTE");
            case "DOCENTE_ORGANIZADOR" -> List.of("ROLE_USUARIO", "ROLE_DOCENTE", "ROLE_DOCENTE_ORGANIZADOR");
            case "GENERAL_INVITADO" -> List.of("ROLE_USUARIO", "ROLE_GENERAL_INVITADO");
            case "ADMINISTRADOR" -> List.of("ROLE_USUARIO", "ROLE_ADMINISTRADOR");
            default -> throw new IllegalArgumentException("Tipo de usuario desconocido");
        };
        return aprobada ? especificos : List.of("ROLE_USUARIO");
    }
}
