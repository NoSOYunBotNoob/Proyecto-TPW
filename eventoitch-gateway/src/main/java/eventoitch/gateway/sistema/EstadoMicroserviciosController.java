package eventoitch.gateway.sistema;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

@RestController
@RequestMapping("/backend/sistema")
public class EstadoMicroserviciosController {
    private static final String AUTH_ME = "http://eventoitch-autenticacion/api/autenticaciones/me";
    private static final String ROL_ADMINISTRADOR = "ROLE_ADMINISTRADOR";
    private static final String GATEWAY_APP_ID = "eventoitch-gateway";
    private static final ParameterizedTypeReference<Map<String, Object>> MAPA = new ParameterizedTypeReference<>() {};

    private record MicroservicioEsperado(String id, String nombre) {}

    private static final List<MicroservicioEsperado> CATALOGO = List.of(
            new MicroservicioEsperado("eventoitch-autenticacion", "Autenticación"),
            new MicroservicioEsperado("eventoitch-usuarios", "Usuarios"),
            new MicroservicioEsperado("eventoitch-categorias", "Categorías"),
            new MicroservicioEsperado("eventoitch-espacios", "Espacios"),
            new MicroservicioEsperado("eventoitch-eventos", "Eventos"),
            new MicroservicioEsperado("eventoitchAgenda2", "Agenda"),
            new MicroservicioEsperado("eventoitchInscripciones2", "Inscripciones"),
            new MicroservicioEsperado("eventoitchQr2", "Códigos QR"),
            new MicroservicioEsperado("asistencia", "Asistencia"),
            new MicroservicioEsperado("constancias", "Constancias"),
            new MicroservicioEsperado("eventoitch-notificaciones", "Notificaciones"),
            new MicroservicioEsperado("eventoitch-clima", "Clima"),
            new MicroservicioEsperado("eventoitch-reportes", "Reportes"));

    private final WebClient clienteAutenticacion;
    private final WebClient clienteEureka;
    private final String eurekaAppsUrl;
    private final String eurekaAuthHeader;

    public EstadoMicroserviciosController(WebClient clienteSesion,
            @Value("${eureka.client.service-url.defaultZone}") String defaultZone) {
        this.clienteAutenticacion = clienteSesion;
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 2500)
                .responseTimeout(Duration.ofSeconds(3))
                .followRedirect(false);
        this.clienteEureka = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(config -> config.defaultCodecs().maxInMemorySize(1048576))
                .build();
        DestinoEureka destino = construirDestinoEureka(defaultZone);
        this.eurekaAppsUrl = destino.urlApps();
        this.eurekaAuthHeader = destino.authHeader();
    }

    @GetMapping("/microservicios")
    public Mono<Map<String, Object>> consultar(ServerWebExchange exchange) {
        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        }
        String token = authorization.substring("Bearer ".length());
        return verificarAdministrador(token)
                .then(consultarEureka());
    }

    private Mono<Void> verificarAdministrador(String token) {
        return clienteAutenticacion.get()
                .uri(AUTH_ME)
                .headers(headers -> headers.setBearerAuth(token))
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(MAPA).switchIfEmpty(Mono.error(
                                new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Respuesta de identidad vacia")));
                    }
                    return response.releaseBody().then(Mono.<Map<String, Object>>error(
                            new ResponseStatusException(response.statusCode(), "No fue posible validar la sesion")));
                })
                .onErrorMap(error -> !(error instanceof ResponseStatusException),
                        error -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                                "No fue posible conectar con Autenticacion"))
                .flatMap(identidad -> {
                    boolean aprobada = Boolean.TRUE.equals(identidad.get("aprobada"));
                    boolean admin = false;
                    Object rolesObj = identidad.get("roles");
                    if (rolesObj instanceof Collection<?> roles) {
                        for (Object rol : roles) {
                            if (ROL_ADMINISTRADOR.equals(String.valueOf(rol))) {
                                admin = true;
                                break;
                            }
                        }
                    }
                    if (!aprobada || !admin) {
                        return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN,
                                "Solo el administrador puede consultar el estado de los microservicios"));
                    }
                    return Mono.empty();
                });
    }

    private Mono<Map<String, Object>> consultarEureka() {
        WebClient.RequestHeadersSpec<?> request = clienteEureka.get()
                .uri(eurekaAppsUrl)
                .accept(MediaType.APPLICATION_JSON);
        if (eurekaAuthHeader != null) {
            request = request.header(HttpHeaders.AUTHORIZATION, eurekaAuthHeader);
        }
        return request.exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(MAPA)
                                .map(payload -> construirRespuesta(true, null, payload));
                    }
                    return response.releaseBody().thenReturn(
                            construirRespuesta(false, "Eureka devolvio estado HTTP " + response.statusCode().value(), Map.of()));
                })
                .onErrorResume(error -> Mono.just(
                        construirRespuesta(false, "No fue posible conectar con Eureka", Map.of())));
    }

    private Map<String, Object> construirRespuesta(boolean eurekaDisponible, String mensaje,
            Map<String, Object> payload) {
        Map<String, EstadoAplicacion> registrados = extraerAplicaciones(payload);
        List<Map<String, Object>> servicios = new ArrayList<>();
        int activos = 0;

        for (MicroservicioEsperado item : CATALOGO) {
            EstadoAplicacion estadoApp = registrados.remove(item.id().toLowerCase(Locale.ROOT));
            boolean activo = eurekaDisponible && estadoApp != null && estadoApp.instanciasActivas() > 0;
            if (activo) {
                activos++;
            }
            String estadoTexto = !eurekaDisponible ? "DOWN" : (estadoApp != null ? estadoApp.estado() : "DOWN");
            int instActivas = eurekaDisponible && estadoApp != null ? estadoApp.instanciasActivas() : 0;
            int instTotales = eurekaDisponible && estadoApp != null ? estadoApp.instanciasTotales() : 0;

            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("id", item.id());
            fila.put("nombre", item.nombre());
            fila.put("estado", estadoTexto);
            fila.put("activo", activo);
            fila.put("instanciasActivas", instActivas);
            fila.put("instanciasTotales", instTotales);
            servicios.add(fila);
        }

        for (EstadoAplicacion extra : registrados.values()) {
            if (GATEWAY_APP_ID.equalsIgnoreCase(extra.nombreOriginal())) {
                continue;
            }
            boolean activo = eurekaDisponible && extra.instanciasActivas() > 0;
            if (activo) {
                activos++;
            }
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("id", extra.nombreOriginal());
            fila.put("nombre", extra.nombreOriginal());
            fila.put("estado", extra.estado());
            fila.put("activo", activo);
            fila.put("instanciasActivas", extra.instanciasActivas());
            fila.put("instanciasTotales", extra.instanciasTotales());
            servicios.add(fila);
        }

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("eurekaDisponible", eurekaDisponible);
        if (mensaje != null) {
            resultado.put("mensaje", mensaje);
        }
        resultado.put("consultadoEn", Instant.now().toString());
        resultado.put("total", servicios.size());
        resultado.put("activos", activos);
        resultado.put("caidos", servicios.size() - activos);
        resultado.put("servicios", servicios);
        return resultado;
    }

    private Map<String, EstadoAplicacion> extraerAplicaciones(Map<String, Object> payload) {
        Map<String, EstadoAplicacion> mapa = new LinkedHashMap<>();
        if (payload == null) {
            return mapa;
        }
        Object applicationsObj = payload.get("applications");
        if (!(applicationsObj instanceof Map<?, ?> applications)) {
            return mapa;
        }
        List<Map<?, ?>> apps = comoListaDeMapas(applications.get("application"));
        for (Map<?, ?> app : apps) {
            Object nombreObj = app.get("name");
            if (nombreObj == null) {
                continue;
            }
            String nombre = String.valueOf(nombreObj).trim();
            if (nombre.isEmpty()) {
                continue;
            }
            List<Map<?, ?>> instancias = comoListaDeMapas(app.get("instance"));
            int totales = instancias.size();
            int activas = 0;
            String primerEstado = null;
            for (Map<?, ?> instancia : instancias) {
                Object statusObj = instancia.get("status");
                String status = statusObj != null ? String.valueOf(statusObj).trim() : "";
                if (primerEstado == null && !status.isEmpty()) {
                    primerEstado = status;
                }
                if ("UP".equalsIgnoreCase(status)) {
                    activas++;
                }
            }
            String estadoFinal = activas > 0 ? "UP" : (primerEstado != null ? primerEstado : "DOWN");
            mapa.put(nombre.toLowerCase(Locale.ROOT), new EstadoAplicacion(nombre, estadoFinal, activas, totales));
        }
        return mapa;
    }

    private static List<Map<?, ?>> comoListaDeMapas(Object valor) {
        List<Map<?, ?>> lista = new ArrayList<>();
        if (valor instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> map) {
                    lista.add(map);
                }
            }
        } else if (valor instanceof Map<?, ?> map) {
            lista.add(map);
        }
        return lista;
    }

    private static DestinoEureka construirDestinoEureka(String defaultZone) {
        String url = "http://localhost:9099/eureka/apps";
        if (defaultZone != null && !defaultZone.isBlank()) {
            String primera = defaultZone.split(",")[0].trim();
            if (!primera.endsWith("/")) {
                primera = primera + "/";
            }
            url = primera + "apps";
        }
        try {
            URI uri = URI.create(url);
            String rawUserInfo = uri.getRawUserInfo();
            if (rawUserInfo == null || rawUserInfo.isBlank()) {
                return new DestinoEureka(url, null);
            }
            int sep = rawUserInfo.indexOf(':');
            String user = sep >= 0 ? rawUserInfo.substring(0, sep) : rawUserInfo;
            String pass = sep >= 0 ? rawUserInfo.substring(sep + 1) : "";
            String credenciales = URLDecoder.decode(user, StandardCharsets.UTF_8) + ":"
                    + URLDecoder.decode(pass, StandardCharsets.UTF_8);
            String authHeader = "Basic " + Base64.getEncoder()
                    .encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));
            String cleanUrl = new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(),
                    uri.getPath(), uri.getQuery(), uri.getFragment()).toASCIIString();
            return new DestinoEureka(cleanUrl, authHeader);
        } catch (IllegalArgumentException | URISyntaxException ex) {
            return new DestinoEureka(url, null);
        }
    }

    private record DestinoEureka(String urlApps, String authHeader) {}

    private record EstadoAplicacion(String nombreOriginal, String estado, int instanciasActivas, int instanciasTotales) {}
}
