package com.eventoitch.notificaciones.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

public final class Identidad {
    private Identidad() {}
    public static Jwt jwt() {
        var a=SecurityContextHolder.getContext().getAuthentication();
        if(a==null || !(a.getPrincipal() instanceof Jwt j)) throw new AccessDeniedException("Se requiere identidad autenticada");
        return j;
    }
    public static boolean interno() { return "service".equals(jwt().getClaimAsString("token_use")); }
    public static boolean rol(String rol) {
        var a=SecurityContextHolder.getContext().getAuthentication();
        return a!=null && a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_"+rol));
    }
    public static Long usuarioId() {
        Jwt j=jwt();
        if(!"user".equals(j.getClaimAsString("token_use")) || !(j.getClaim("usuarioId") instanceof Number n))
            throw new AccessDeniedException("El token de servicio no representa a una persona");
        return n.longValue();
    }
    public static boolean administrador() { return rol("ADMINISTRADOR"); }
    public static boolean organizador() { return rol("ESTUDIANTE_ORGANIZADOR") || rol("DOCENTE_ORGANIZADOR"); }
    public static boolean docente() { return rol("DOCENTE"); }
    public static void propio(Long id) {
        if(!administrador() && !usuarioId().equals(id)) throw new AccessDeniedException("El recurso pertenece a otro usuario");
    }
}
