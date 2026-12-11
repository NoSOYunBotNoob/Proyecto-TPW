package eventoitch.gateway.sesion;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.server.csrf.CookieServerCsrfTokenRepository;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/backend/sesion")
public class SesionWebController {
    private static final String AUTH = "http://eventoitch-autenticacion/api/autenticaciones";
    private static final ParameterizedTypeReference<Map<String, Object>> MAPA = new ParameterizedTypeReference<>() {};
    private final WebClient client;
    private final CookieSesionService cookies;
    private final CookieServerCsrfTokenRepository csrf;

    public SesionWebController(WebClient clienteSesion, CookieSesionService cookies,
            CookieServerCsrfTokenRepository csrf) {
        this.client = clienteSesion;
        this.cookies = cookies;
        this.csrf = csrf;
    }

    public record Credenciales(@NotBlank @Size(max = 100) String username,
            @NotBlank @Size(min = 8, max = 72) String password) {
        @Override public String toString() { return "Credenciales[ocultas]"; }
    }

    @GetMapping("/csrf")
    public Mono<Map<String, String>> csrf(ServerWebExchange exchange) {
        Mono<CsrfToken> token = exchange.getAttribute(CsrfToken.class.getName());
        if (token == null) return Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        return token.map(value -> Map.of("headerName", value.getHeaderName(), "csrfToken", value.getToken()));
    }

    @PostMapping("/login")
    public Mono<Map<String, Object>> login(@Valid @RequestBody Credenciales credenciales, ServerWebExchange exchange) {
        if (cookies.leer(exchange) != null) {
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "Cierra la sesion actual antes de ingresar"));
        }
        return consultar(client.post().uri(AUTH + "/login").bodyValue(credenciales))
                .flatMap(data -> {
                    Object value = data.get("token");
                    if (!(value instanceof String token) || token.isBlank()) {
                        return Mono.error(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Login incompleto"));
                    }
                    Instant expira = cookies.expiracionConfirmada(token);
                    cookies.guardar(exchange, token, expira);
                    Map<String, Object> visible = identidad(data);
                    visible.put("username", credenciales.username());
                    visible.put("expiraEn", expira.toString());
                    return csrf.saveToken(exchange, null).thenReturn(visible);
                });
    }

    @GetMapping("/me")
    public Mono<Map<String, Object>> me(ServerWebExchange exchange) {
        // El filtro ya ha extraido la cookie; nunca se acepta Bearer del navegador.
        String authorization = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authorization == null) return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        String token = authorization.substring("Bearer ".length());
        return consultar(client.get().uri(AUTH + "/me").headers(headers -> headers.setBearerAuth(token)))
                .map(data -> {
                    Map<String, Object> visible = identidad(data);
                    visible.put("expiraEn", cookies.expiracionConfirmada(token).toString());
                    return visible;
                });
    }

    @PostMapping("/logout")
    public Mono<Map<String, Object>> logout(ServerWebExchange exchange) {
        String token = cookies.leer(exchange);
        Mono<Map<String, Object>> resultado;
        if (token == null) resultado = Mono.just(Map.of("revocada", true));
        else resultado = client.post().uri(AUTH + "/logout").headers(headers -> headers.setBearerAuth(token))
                .exchangeToMono(response -> {
                    int status = response.statusCode().value();
                    boolean revocada = response.statusCode().is2xxSuccessful() || status == 401;
                    return response.releaseBody().thenReturn(Map.<String, Object>of("revocada", revocada));
                }).onErrorReturn(Map.of("revocada", false));
        return resultado.flatMap(data -> {
            cookies.borrar(exchange);
            return csrf.saveToken(exchange, null).thenReturn(data);
        });
    }

    private Mono<Map<String, Object>> consultar(WebClient.RequestHeadersSpec<?> request) {
        return request.exchangeToMono(response -> {
            if (response.statusCode().is2xxSuccessful()) {
                return response.bodyToMono(MAPA).switchIfEmpty(Mono.error(
                        new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Respuesta de identidad vacia")));
            }
            return response.releaseBody().then(Mono.<Map<String, Object>>error(
                    new ResponseStatusException(response.statusCode(), "Autenticacion no pudo validar la operacion")));
        }).onErrorMap(error -> !(error instanceof ResponseStatusException), error ->
                new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No fue posible conectar con Autenticacion"));
    }

    private static Map<String, Object> identidad(Map<String, Object> data) {
        Map<String, Object> visible = new LinkedHashMap<>();
        for (String key : List.of("id", "usuarioId", "username", "tipoUsuario", "aprobada", "roles", "solicitudOrganizador")) {
            if (data.get(key) != null) visible.put(key, data.get(key));
        }
        return visible;
    }
}
