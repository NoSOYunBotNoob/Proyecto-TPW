package com.eventoitch.notificaciones.client;

import java.util.HashSet;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import feign.FeignException;

@Component
public class SesionesAutenticacionClient {
    private final AutenticacionApi api;

    public SesionesAutenticacionClient(AutenticacionApi api) {
        this.api = api;
    }

    public void validar(Jwt token) {
        AutenticacionApi.Sesion sesion;
        try {
            sesion = api.validar(new AutenticacionApi.Solicitud(token.getTokenValue()));
        } catch (FeignException ex) {
            if (ex.status() == 401) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion invalida o revocada");
            }
            throw indisponible();
        }
        Long usuarioId = ((Number) token.getClaim("usuarioId")).longValue();
        if (sesion == null || !Objects.equals(sesion.jti(), token.getId())
                || !usuarioId.equals(sesion.usuarioId()) || !token.getSubject().equals(sesion.username())
                || !Objects.equals(sesion.expiraEn(), token.getExpiresAt())
                || sesion.aprobada() != Boolean.TRUE.equals(token.getClaimAsBoolean("aprobada"))
                || sesion.organizadorAprobado() != Boolean.TRUE.equals(token.getClaimAsBoolean("organizadorAprobado"))
                || sesion.roles() == null
                || !new HashSet<>(sesion.roles()).equals(new HashSet<>(token.getClaimAsStringList("roles")))) {
            throw indisponible();
        }
    }

    private static ResponseStatusException indisponible() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Autenticacion no disponible o respuesta interna incompatible");
    }
}
