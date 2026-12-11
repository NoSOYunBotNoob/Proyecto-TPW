package com.eventoitch.notificaciones.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Lectura de la identidad validada de esta peticion; no decide propiedad ni consulta datos. */
public final class Identidad {
    private Identidad() {}

    public static Jwt jwt() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || !(autenticacion.getPrincipal() instanceof Jwt token)) {
            throw new AccessDeniedException("Se requiere identidad autenticada");
        }
        return token;
    }

    public static boolean interno() {
        return "service".equals(jwt().getClaimAsString("token_use"));
    }

    public static Long usuarioId() {
        Jwt token = jwt();
        if (!"user".equals(token.getClaimAsString("token_use"))
                || !(token.getClaim("usuarioId") instanceof Number numero) || numero.longValue() <= 0) {
            throw new AccessDeniedException("El token interno no representa a una persona");
        }
        return numero.longValue();
    }

    public static boolean rol(String nombre) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.isAuthenticated()
                && autenticacion.getAuthorities().stream()
                    .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_" + nombre));
    }

    public static boolean administrador() {
        return rol("ADMINISTRADOR");
    }

    public static boolean organizador() {
        return rol("ORGANIZADOR");
    }

    public static boolean docente() {
        return rol("DOCENTE");
    }
}
