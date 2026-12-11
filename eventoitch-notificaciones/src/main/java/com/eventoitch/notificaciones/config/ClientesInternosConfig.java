package com.eventoitch.notificaciones.config;

import java.util.Set;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import com.eventoitch.notificaciones.security.TokenInternoService;

/** Transporte Feign: el token interno se genera localmente y sustituye el bearer del usuario. */
@Configuration(proxyBeanMethods = false)
public class ClientesInternosConfig {
    private static final Set<String> SERVICIOS_INTERNOS = Set.of(
            "asistencia",
            "constancias",
            "eventoitch-autenticacion",
            "eventoitch-categorias",
            "eventoitch-clima",
            "eventoitch-espacios",
            "eventoitch-eventos",
            "eventoitch-notificaciones",
            "eventoitch-reportes",
            "eventoitch-usuarios",
            "eventoitchAgenda2",
            "eventoitchInscripciones2",
            "eventoitchQr2");

    @Bean
    RequestInterceptor jwtInternoFeign(TokenInternoService tokens) {
        return template -> {
            if (SERVICIOS_INTERNOS.contains(template.feignTarget().name())) {
                template.removeHeader(HttpHeaders.AUTHORIZATION);
                template.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.obtenerToken());
            }
        };
    }
}
