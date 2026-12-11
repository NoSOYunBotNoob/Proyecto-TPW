package eventoitch.gateway.config;

import java.util.Arrays;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.util.unit.DataSize;

/** Rutas humanas explicitas. El dominio conserva autenticacion, roles y propiedad. */
@Configuration
public class RutasGatewayConfig {

    private final DataSize maxRequestSize;

    public RutasGatewayConfig(@Value("${gateway.max-request-size}") String maxRequestSize) {
        this.maxRequestSize = DataSize.parse(maxRequestSize);
        if (this.maxRequestSize.toBytes() <= 0) {
            throw new IllegalArgumentException("GATEWAY_MAX_REQUEST_SIZE debe ser positivo");
        }
    }

    @Bean
    RouteLocator rutasPublicas(RouteLocatorBuilder builder) {
        RouteLocatorBuilder.Builder rutas = builder.routes();

        // asistencia
        registrar(rutas, "asistencia", "asistencia", HttpMethod.DELETE,
                "/api/asistencia/{id:-?[0-9]+}");
        registrar(rutas, "asistencia", "asistencia", HttpMethod.GET,
                "/api/asistencia",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}/conteo",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}/estudiante/{idEstudiante:-?[0-9]+}",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}/estudiante/{idEstudiante:-?[0-9]+}/resumen",
                "/api/asistencia/{id:-?[0-9]+}");
        registrar(rutas, "asistencia", "asistencia", HttpMethod.HEAD,
                "/api/asistencia",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}/conteo",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}/estudiante/{idEstudiante:-?[0-9]+}",
                "/api/asistencia/evento/{idEvento:-?[0-9]+}/estudiante/{idEstudiante:-?[0-9]+}/resumen",
                "/api/asistencia/{id:-?[0-9]+}");
        registrar(rutas, "asistencia", "asistencia", HttpMethod.POST,
                "/api/asistencia");
        registrar(rutas, "asistencia", "asistencia", HttpMethod.PUT,
                "/api/asistencia/{id:-?[0-9]+}");

        // constancias
        registrar(rutas, "constancias", "constancias", HttpMethod.DELETE,
                "/api/constancia/{id:-?[0-9]+}");
        registrar(rutas, "constancias", "constancias", HttpMethod.GET,
                "/api/constancia",
                "/api/constancia/estudiante/{idEstudiante:-?[0-9]+}",
                "/api/constancia/{id:-?[0-9]+}",
                "/api/constancia/{id:-?[0-9]+}/pdf");
        registrar(rutas, "constancias", "constancias", HttpMethod.HEAD,
                "/api/constancia",
                "/api/constancia/estudiante/{idEstudiante:-?[0-9]+}",
                "/api/constancia/{id:-?[0-9]+}",
                "/api/constancia/{id:-?[0-9]+}/pdf");
        registrar(rutas, "constancias", "constancias", HttpMethod.POST,
                "/api/constancia");
        registrar(rutas, "constancias", "constancias", HttpMethod.PUT,
                "/api/constancia/{id:-?[0-9]+}");

        // eventoitch-autenticacion
        registrar(rutas, "autenticacion", "eventoitch-autenticacion", HttpMethod.DELETE,
                "/api/autenticaciones/{id:-?[0-9]+}");
        registrar(rutas, "autenticacion", "eventoitch-autenticacion", HttpMethod.GET,
                "/api/autenticaciones",
                "/api/autenticaciones/me",
                "/api/autenticaciones/{id:-?[0-9]+}");
        registrar(rutas, "autenticacion", "eventoitch-autenticacion", HttpMethod.HEAD,
                "/api/autenticaciones",
                "/api/autenticaciones/me",
                "/api/autenticaciones/{id:-?[0-9]+}");
        registrar(rutas, "autenticacion", "eventoitch-autenticacion", HttpMethod.POST,
                "/api/autenticaciones",
                "/api/autenticaciones/registro",
                "/api/autenticaciones/me/solicitud-organizador");
        registrar(rutas, "autenticacion", "eventoitch-autenticacion", HttpMethod.PUT,
                "/api/autenticaciones/me",
                "/api/autenticaciones/{id:-?[0-9]+}",
                "/api/autenticaciones/{id:-?[0-9]+}/aprobacion",
                "/api/autenticaciones/{id:-?[0-9]+}/solicitud-organizador",
                "/api/roles/{id:-?[0-9]+}/descripcion");

        // eventoitch-categorias
        registrar(rutas, "categorias", "eventoitch-categorias", HttpMethod.DELETE,
                "/api/categoria/{id:-?[0-9]+}");
        registrar(rutas, "categorias", "eventoitch-categorias", HttpMethod.GET,
                "/api/categoria",
                "/api/categoria/buscar",
                "/api/categoria/{id:-?[0-9]+}");
        registrar(rutas, "categorias", "eventoitch-categorias", HttpMethod.HEAD,
                "/api/categoria",
                "/api/categoria/buscar",
                "/api/categoria/{id:-?[0-9]+}");
        registrar(rutas, "categorias", "eventoitch-categorias", HttpMethod.POST,
                "/api/categoria");
        registrar(rutas, "categorias", "eventoitch-categorias", HttpMethod.PUT,
                "/api/categoria/{id:-?[0-9]+}");

        // eventoitch-clima
        registrar(rutas, "clima", "eventoitch-clima", HttpMethod.DELETE,
                "/api/clima/{id:-?[0-9]+}");
        registrar(rutas, "clima", "eventoitch-clima", HttpMethod.GET,
                "/api/clima/alertas",
                "/api/clima/evaluaciones/{id:-?[0-9]+}",
                "/api/clima/evento/{eventoId:-?[0-9]+}",
                "/api/clima/historial",
                "/api/clima/{id:-?[0-9]+}");
        registrar(rutas, "clima", "eventoitch-clima", HttpMethod.HEAD,
                "/api/clima/alertas",
                "/api/clima/evaluaciones/{id:-?[0-9]+}",
                "/api/clima/evento/{eventoId:-?[0-9]+}",
                "/api/clima/historial",
                "/api/clima/{id:-?[0-9]+}");
        registrar(rutas, "clima", "eventoitch-clima", HttpMethod.POST,
                "/api/clima/consultar",
                "/api/clima/evaluaciones");

        // eventoitch-espacios
        registrar(rutas, "espacios", "eventoitch-espacios", HttpMethod.DELETE,
                "/api/espacio/{id:-?[0-9]+}",
                "/api/tipoEspacio/{id:-?[0-9]+}");
        registrar(rutas, "espacios", "eventoitch-espacios", HttpMethod.GET,
                "/api/espacio",
                "/api/espacio/buscar",
                "/api/espacio/buscar/estado",
                "/api/espacio/buscar/estatus",
                "/api/espacio/buscar/tipo",
                "/api/espacio/{id:-?[0-9]+}",
                "/api/espacio/{id:-?[0-9]+}/foto",
                "/api/tipoEspacio",
                "/api/tipoEspacio/buscar",
                "/api/tipoEspacio/{id:-?[0-9]+}");
        registrar(rutas, "espacios", "eventoitch-espacios", HttpMethod.HEAD,
                "/api/espacio",
                "/api/espacio/buscar",
                "/api/espacio/buscar/estado",
                "/api/espacio/buscar/estatus",
                "/api/espacio/buscar/tipo",
                "/api/espacio/{id:-?[0-9]+}",
                "/api/espacio/{id:-?[0-9]+}/foto",
                "/api/tipoEspacio",
                "/api/tipoEspacio/buscar",
                "/api/tipoEspacio/{id:-?[0-9]+}");
        registrar(rutas, "espacios", "eventoitch-espacios", HttpMethod.POST,
                "/api/espacio",
                "/api/tipoEspacio");
        registrar(rutas, "espacios", "eventoitch-espacios", HttpMethod.PUT,
                "/api/espacio/{id:-?[0-9]+}",
                "/api/espacio/{id:-?[0-9]+}/foto",
                "/api/tipoEspacio/{id:-?[0-9]+}");

        // eventoitch-eventos
        registrar(rutas, "eventos", "eventoitch-eventos", HttpMethod.DELETE,
                "/api/evento/{id:-?[0-9]+}");
        registrar(rutas, "eventos", "eventoitch-eventos", HttpMethod.GET,
                "/api/publico/eventos",
                "/api/publico/eventos/{id:-?[0-9]+}",
                "/api/evento",
                "/api/evento/buscar",
                "/api/evento/buscar/espacio",
                "/api/evento/{id:-?[0-9]+}",
                "/api/evento/{id:-?[0-9]+}/espacio",
                "/api/evento/{id:-?[0-9]+}/historial");
        registrar(rutas, "eventos", "eventoitch-eventos", HttpMethod.HEAD,
                "/api/publico/eventos",
                "/api/publico/eventos/{id:-?[0-9]+}",
                "/api/evento",
                "/api/evento/buscar",
                "/api/evento/buscar/espacio",
                "/api/evento/{id:-?[0-9]+}",
                "/api/evento/{id:-?[0-9]+}/espacio",
                "/api/evento/{id:-?[0-9]+}/historial");
        registrar(rutas, "eventos", "eventoitch-eventos", HttpMethod.POST,
                "/api/evento");
        registrar(rutas, "eventos", "eventoitch-eventos", HttpMethod.PUT,
                "/api/evento/{id:-?[0-9]+}",
                "/api/evento/{id:-?[0-9]+}/estado",
                "/api/evento/{id:-?[0-9]+}/sede");

        // eventoitch-notificaciones
        registrar(rutas, "notificaciones", "eventoitch-notificaciones", HttpMethod.DELETE,
                "/api/notificaciones/{id:-?[0-9]+}");
        registrar(rutas, "notificaciones", "eventoitch-notificaciones", HttpMethod.GET,
                "/api/notificaciones",
                "/api/notificaciones/no-leidas",
                "/api/notificaciones/tipos",
                "/api/notificaciones/usuario/{usuarioId:-?[0-9]+}",
                "/api/notificaciones/usuario/{usuarioId:-?[0-9]+}/no-leidas",
                "/api/notificaciones/{id:-?[0-9]+}");
        registrar(rutas, "notificaciones", "eventoitch-notificaciones", HttpMethod.HEAD,
                "/api/notificaciones",
                "/api/notificaciones/no-leidas",
                "/api/notificaciones/tipos",
                "/api/notificaciones/usuario/{usuarioId:-?[0-9]+}",
                "/api/notificaciones/usuario/{usuarioId:-?[0-9]+}/no-leidas",
                "/api/notificaciones/{id:-?[0-9]+}");
        registrar(rutas, "notificaciones", "eventoitch-notificaciones", HttpMethod.POST,
                "/api/notificaciones",
                "/api/notificaciones/{id:-?[0-9]+}/enviar-correo",
                "/api/notificaciones/{id:-?[0-9]+}/reintentar-correo");
        registrar(rutas, "notificaciones", "eventoitch-notificaciones", HttpMethod.PUT,
                "/api/notificaciones/{id:-?[0-9]+}/leer");

        // eventoitch-reportes
        registrar(rutas, "reportes", "eventoitch-reportes", HttpMethod.GET,
                "/api/reportes/asistencia",
                "/api/reportes/asistencia/pdf",
                "/api/reportes/asistencias/evento/{idEvento:-?[0-9]+}/pdf",
                "/api/reportes/categorias",
                "/api/reportes/categorias/pdf",
                "/api/reportes/espacios",
                "/api/reportes/espacios/pdf",
                "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion",
                "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion/pdf",
                "/api/reportes/eventos",
                "/api/reportes/eventos/pdf",
                "/api/reportes/inscripciones",
                "/api/reportes/inscripciones/pdf");
        registrar(rutas, "reportes", "eventoitch-reportes", HttpMethod.HEAD,
                "/api/reportes/asistencia",
                "/api/reportes/asistencia/pdf",
                "/api/reportes/asistencias/evento/{idEvento:-?[0-9]+}/pdf",
                "/api/reportes/categorias",
                "/api/reportes/categorias/pdf",
                "/api/reportes/espacios",
                "/api/reportes/espacios/pdf",
                "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion",
                "/api/reportes/estudiantes/{estudianteId:-?[0-9]+}/participacion/pdf",
                "/api/reportes/eventos",
                "/api/reportes/eventos/pdf",
                "/api/reportes/inscripciones",
                "/api/reportes/inscripciones/pdf");

        // eventoitch-usuarios
        registrar(rutas, "usuarios", "eventoitch-usuarios", HttpMethod.DELETE,
                "/api/docentes/{id:-?[0-9]+}",
                "/api/estudiantes/{id:-?[0-9]+}",
                "/api/usuarios/{id:-?[0-9]+}",
                "/api/usuarios/{id:-?[0-9]+}/foto");
        registrar(rutas, "usuarios", "eventoitch-usuarios", HttpMethod.GET,
                "/api/docentes",
                "/api/docentes/activos",
                "/api/docentes/me",
                "/api/docentes/{id:-?[0-9]+}",
                "/api/estudiantes",
                "/api/estudiantes/activos",
                "/api/estudiantes/me",
                "/api/estudiantes/{id:-?[0-9]+}",
                "/api/usuarios",
                "/api/usuarios/activos",
                "/api/usuarios/email/{email}",
                "/api/usuarios/me",
                "/api/usuarios/nombre/{nombre}",
                "/api/usuarios/organizadores",
                "/api/usuarios/organizadores/{id:-?[0-9]+}",
                "/api/usuarios/telefono/{telefono}",
                "/api/usuarios/{id:-?[0-9]+}",
                "/api/usuarios/{id:-?[0-9]+}/foto");
        registrar(rutas, "usuarios", "eventoitch-usuarios", HttpMethod.HEAD,
                "/api/docentes",
                "/api/docentes/activos",
                "/api/docentes/me",
                "/api/docentes/{id:-?[0-9]+}",
                "/api/estudiantes",
                "/api/estudiantes/activos",
                "/api/estudiantes/me",
                "/api/estudiantes/{id:-?[0-9]+}",
                "/api/usuarios",
                "/api/usuarios/activos",
                "/api/usuarios/email/{email}",
                "/api/usuarios/me",
                "/api/usuarios/nombre/{nombre}",
                "/api/usuarios/organizadores",
                "/api/usuarios/organizadores/{id:-?[0-9]+}",
                "/api/usuarios/telefono/{telefono}",
                "/api/usuarios/{id:-?[0-9]+}",
                "/api/usuarios/{id:-?[0-9]+}/foto");
        registrar(rutas, "usuarios", "eventoitch-usuarios", HttpMethod.POST,
                "/api/docentes",
                "/api/estudiantes",
                "/api/usuarios");
        registrar(rutas, "usuarios", "eventoitch-usuarios", HttpMethod.PUT,
                "/api/docentes/{id:-?[0-9]+}",
                "/api/estudiantes/{id:-?[0-9]+}",
                "/api/usuarios/{id:-?[0-9]+}",
                "/api/usuarios/{id:-?[0-9]+}/foto");

        // eventoitchAgenda2
        registrar(rutas, "agenda", "eventoitchAgenda2", HttpMethod.DELETE,
                "/api/agenda/{id:-?[0-9]+}",
                "/api/agenda/{id:-?[0-9]+}/sesiones/{fechaOriginal}");
        registrar(rutas, "agenda", "eventoitchAgenda2", HttpMethod.GET,
                "/api/publico/agendas",
                "/api/agenda",
                "/api/agenda/avisos",
                "/api/agenda/disponibilidad",
                "/api/agenda/evaluaciones-clima",
                "/api/agenda/evento/{idEvento:-?[0-9]+}",
                "/api/agenda/qr/pendientes",
                "/api/agenda/sesiones",
                "/api/agenda/{id:-?[0-9]+}",
                "/api/agenda/{id:-?[0-9]+}/sesiones",
                "/api/agenda/{id:-?[0-9]+}/sesiones/historial");
        registrar(rutas, "agenda", "eventoitchAgenda2", HttpMethod.HEAD,
                "/api/publico/agendas",
                "/api/agenda",
                "/api/agenda/avisos",
                "/api/agenda/disponibilidad",
                "/api/agenda/evaluaciones-clima",
                "/api/agenda/evento/{idEvento:-?[0-9]+}",
                "/api/agenda/qr/pendientes",
                "/api/agenda/sesiones",
                "/api/agenda/{id:-?[0-9]+}",
                "/api/agenda/{id:-?[0-9]+}/sesiones",
                "/api/agenda/{id:-?[0-9]+}/sesiones/historial");
        registrar(rutas, "agenda", "eventoitchAgenda2", HttpMethod.POST,
                "/api/agenda",
                "/api/agenda/sesiones/{id:-?[0-9]+}/evaluar-clima");
        registrar(rutas, "agenda", "eventoitchAgenda2", HttpMethod.PUT,
                "/api/agenda/espacios/{id:-?[0-9]+}/ubicacion-clima",
                "/api/agenda/evento/{idEvento:-?[0-9]+}/cancelar",
                "/api/agenda/evento/{idEvento:-?[0-9]+}/sede",
                "/api/agenda/{id:-?[0-9]+}",
                "/api/agenda/{id:-?[0-9]+}/sesiones/{fechaOriginal}");

        // eventoitchInscripciones2
        registrar(rutas, "inscripciones", "eventoitchInscripciones2", HttpMethod.DELETE,
                "/api/inscripciones/{id:-?[0-9]+}");
        registrar(rutas, "inscripciones", "eventoitchInscripciones2", HttpMethod.GET,
                "/api/inscripciones/solicitudes-participacion/me",
                "/api/inscripciones/solicitudes-participacion/evento/{eventoId:-?[0-9]+}",
                "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}",
                "/api/inscripciones",
                "/api/inscripciones/buscar",
                "/api/inscripciones/estado/{estado}",
                "/api/inscripciones/estudiante/{estudianteId:-?[0-9]+}",
                "/api/inscripciones/evento/{eventoId:-?[0-9]+}",
                "/api/inscripciones/historial/{id:-?[0-9]+}",
                "/api/inscripciones/{id:-?[0-9]+}");
        registrar(rutas, "inscripciones", "eventoitchInscripciones2", HttpMethod.HEAD,
                "/api/inscripciones/solicitudes-participacion/me",
                "/api/inscripciones/solicitudes-participacion/evento/{eventoId:-?[0-9]+}",
                "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}",
                "/api/inscripciones",
                "/api/inscripciones/buscar",
                "/api/inscripciones/estado/{estado}",
                "/api/inscripciones/estudiante/{estudianteId:-?[0-9]+}",
                "/api/inscripciones/evento/{eventoId:-?[0-9]+}",
                "/api/inscripciones/historial/{id:-?[0-9]+}",
                "/api/inscripciones/{id:-?[0-9]+}");
        registrar(rutas, "inscripciones", "eventoitchInscripciones2", HttpMethod.POST,
                "/api/inscripciones/solicitudes-participacion",
                "/api/inscripciones");
        registrar(rutas, "inscripciones", "eventoitchInscripciones2", HttpMethod.PUT,
                "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}/cancelar",
                "/api/inscripciones/solicitudes-participacion/{id:-?[0-9]+}/decision",
                "/api/inscripciones/{id:-?[0-9]+}");

        // eventoitchQr2
        registrar(rutas, "qr", "eventoitchQr2", HttpMethod.DELETE,
                "/api/qr/{id:-?[0-9]+}");
        registrar(rutas, "qr", "eventoitchQr2", HttpMethod.GET,
                "/api/qr",
                "/api/qr/agendas/{agendaId:-?[0-9]+}",
                "/api/qr/eventos/{eventoId:-?[0-9]+}",
                "/api/qr/{id:-?[0-9]+}",
                "/api/qr/{id:-?[0-9]+}/imagen");
        registrar(rutas, "qr", "eventoitchQr2", HttpMethod.HEAD,
                "/api/qr",
                "/api/qr/agendas/{agendaId:-?[0-9]+}",
                "/api/qr/eventos/{eventoId:-?[0-9]+}",
                "/api/qr/{id:-?[0-9]+}",
                "/api/qr/{id:-?[0-9]+}/imagen");
        registrar(rutas, "qr", "eventoitchQr2", HttpMethod.POST,
                "/api/qr",
                "/api/qr/escanear",
                "/api/qr/eventos/{eventoId:-?[0-9]+}/generar",
                "/api/qr/validar");
        registrar(rutas, "qr", "eventoitchQr2", HttpMethod.PUT,
                "/api/qr/{id:-?[0-9]+}");

        return rutas.build();
    }

    private void registrar(RouteLocatorBuilder.Builder rutas, String alias,
            String servicio, HttpMethod metodo, String... paths) {
        String[] publicas = Arrays.stream(paths)
                .map(path -> "/backend/" + alias + path)
                .toArray(String[]::new);
        rutas.route(alias + "-" + metodo.name().toLowerCase(Locale.ROOT), predicate -> predicate
                .path(publicas).and().method(metodo)
                .filters(filters -> filters.stripPrefix(2)
                        .removeRequestHeader("Cookie")
                        .removeRequestHeader("Origin")
                        .setResponseHeader("Cache-Control", "no-store")
                        .dedupeResponseHeader("Access-Control-Allow-Origin Access-Control-Allow-Credentials", "RETAIN_FIRST")
                        .setRequestSize(maxRequestSize))
                .uri("lb://" + servicio));
    }
}
