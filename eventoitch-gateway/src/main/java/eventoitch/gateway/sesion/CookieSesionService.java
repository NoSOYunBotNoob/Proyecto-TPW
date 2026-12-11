package eventoitch.gateway.sesion;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import tools.jackson.databind.json.JsonMapper;

/** Transporte del JWT existente. La firma y la sesion las valida Autenticacion. */
@Service
public class CookieSesionService {
    private final boolean secure;
    private final String sameSite;
    private final JsonMapper mapper;

    public CookieSesionService(@Value("${gateway.sesion.cookie-secure}") boolean secure,
            @Value("${gateway.sesion.same-site}") String sameSite,
            @Value("${server.address}") String address, JsonMapper mapper) {
        if (!List.of("Strict", "Lax", "None").contains(sameSite) || (!secure && "None".equals(sameSite))) {
            throw new IllegalArgumentException("SameSite invalido o None sin Secure");
        }
        if (!secure && !List.of("localhost", "127.0.0.1", "::1").contains(address)) {
            throw new IllegalArgumentException("Cookie sin Secure solo permitida con escucha local explicita");
        }
        this.secure = secure;
        this.sameSite = sameSite;
        this.mapper = mapper;
    }

    public String nombre() {
        return secure ? "__Host-eventoitch_session" : "eventoitch_session_local";
    }

    public boolean secure() { return secure; }
    public String sameSite() { return sameSite; }

    public String leer(ServerWebExchange exchange) {
        List<HttpCookie> cookies = exchange.getRequest().getCookies().get(nombre());
        if (cookies == null || cookies.isEmpty()) return null;
        if (cookies.size() != 1 || cookies.getFirst().getValue().length() > 3600
                || !cookies.getFirst().getValue().matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")) {
            borrar(exchange);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion no valida");
        }
        return cookies.getFirst().getValue();
    }

    // Se usa solo tras una respuesta satisfactoria del emisor o de /me.
    // Leer exp no verifica firma ni concede permisos.
    public Instant expiracionConfirmada(String token) {
        try {
            String[] partes = token.split("\\.");
            if (partes.length != 3) throw new IllegalArgumentException();
            long exp = mapper.readTree(Base64.getUrlDecoder().decode(partes[1])).path("exp").asLong(0);
            Instant fecha = Instant.ofEpochSecond(exp);
            if (!fecha.isAfter(Instant.now())) throw new IllegalArgumentException();
            return fecha;
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion vencida o no valida");
        }
    }

    public void guardar(ServerWebExchange exchange, String token, Instant expiraEn) {
        if (token.length() > 3600) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "El token excede el transporte permitido");
        }
        long segundos = Duration.between(Instant.now(), expiraEn).getSeconds();
        if (segundos <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion vencida");
        exchange.getResponse().addCookie(cookie(token).maxAge(Duration.ofSeconds(segundos)).build());
    }

    public void borrar(ServerWebExchange exchange) {
        exchange.getResponse().addCookie(cookie("").maxAge(Duration.ZERO).build());
    }

    private ResponseCookie.ResponseCookieBuilder cookie(String valor) {
        return ResponseCookie.from(nombre(), valor).httpOnly(true).secure(secure)
                .sameSite(sameSite).path("/");
    }
}
