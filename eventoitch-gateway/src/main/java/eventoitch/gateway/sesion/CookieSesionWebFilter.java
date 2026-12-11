package eventoitch.gateway.sesion;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Order(-90) // Despues de Spring Security/CORS/CSRF; antes de controladores y rutas.
public class CookieSesionWebFilter implements WebFilter {
    private final CookieSesionService cookies;
    private final List<String> origins;

    public CookieSesionWebFilter(CookieSesionService cookies,
            @Value("${gateway.web.allowed-origins}") String origins) {
        this.cookies = cookies;
        this.origins = Arrays.stream(origins.split(",")).map(String::trim).toList();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (!path.startsWith("/backend/")) return chain.filter(exchange);
        exchange.getResponse().getHeaders().setCacheControl("no-store");
        if (exchange.getRequest().getHeaders().containsHeader(HttpHeaders.AUTHORIZATION)) {
            exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
            return exchange.getResponse().setComplete();
        }
        HttpMethod method = exchange.getRequest().getMethod();
        String origin = exchange.getRequest().getHeaders().getOrigin();
        if (!List.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.OPTIONS).contains(method) && origin != null) {
            URI uri = exchange.getRequest().getURI();
            String propio = uri.getScheme() + "://" + uri.getRawAuthority();
            if (!origin.equals(propio) && !origins.contains(origin)) {
                exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                return exchange.getResponse().setComplete();
            }
        }
        if (path.equals("/backend/sesion/csrf") || path.equals("/backend/sesion/login")
                || path.equals("/backend/sesion/logout") || HttpMethod.OPTIONS.equals(method)) {
            return chain.filter(exchange);
        }
        if (eventoitch.gateway.config.RutasPublicas.esLectura(method, path)
                || eventoitch.gateway.config.RutasPublicas.esRegistro(method, path)) {
            return chain.filter(exchange.mutate().request(request -> request.headers(headers -> {
                headers.remove(HttpHeaders.COOKIE);
                headers.remove(HttpHeaders.AUTHORIZATION);
            })).build());
        }
        String token = cookies.leer(exchange);
        if (token == null) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        exchange.getResponse().beforeCommit(() -> {
            if (HttpStatus.UNAUTHORIZED.equals(exchange.getResponse().getStatusCode())) cookies.borrar(exchange);
            return Mono.empty();
        });
        return chain.filter(exchange.mutate().request(request -> request.headers(headers -> {
            headers.remove(HttpHeaders.COOKIE);
            headers.setBearerAuth(token);
        })).build());
    }
}
