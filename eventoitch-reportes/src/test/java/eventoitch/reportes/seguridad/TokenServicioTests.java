package eventoitch.reportes.seguridad;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class TokenServicioTests {
    private HttpServer servidor;
    private String url;
    private final AtomicInteger llamadas = new AtomicInteger();
    private final AtomicInteger estado = new AtomicInteger(200);
    private final AtomicReference<String> basic = new AtomicReference<>();
    private final AtomicReference<String> formulario = new AtomicReference<>();
    private static final String SECRETO = "credencial-ficticia-de-prueba-123456789";

    @BeforeEach void iniciar() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/token", intercambio -> {
            llamadas.incrementAndGet();
            basic.set(intercambio.getRequestHeaders().getFirst("Authorization"));
            formulario.set(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] json = "{\"access_token\":\"token-de-servicio\",\"token_type\":\"Bearer\",\"expires_in\":120}".getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().set("Content-Type", "application/json");
            intercambio.sendResponseHeaders(estado.get(), json.length);
            intercambio.getResponseBody().write(json);
            intercambio.close();
        });
        servidor.start();
        url = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/token";
    }

    @AfterEach void cerrar() { servidor.stop(0); }

    @Test void autenticaElBackendYReutilizaElToken() {
        var cliente = new TokenServicio(url, "reportes", SECRETO, new RestTemplate());
        assertEquals("token-de-servicio", cliente.obtener());
        assertEquals("token-de-servicio", cliente.obtener());
        assertEquals(1, llamadas.get());
        assertEquals("Basic " + Base64.getEncoder().encodeToString(("reportes:" + SECRETO).getBytes(StandardCharsets.UTF_8)), basic.get());
        assertEquals("grant_type=client_credentials", formulario.get());
    }

    @Test void explicaQueFaltaLaCredencialDelBackend() {
        var cliente = new TokenServicio(url, "reportes", "", new RestTemplate());
        var error = assertThrows(ResponseStatusException.class, cliente::obtener);
        assertEquals(503, error.getStatusCode().value());
        assertTrue(error.getReason().contains("AUTH_CLIENT_SECRET"));
        assertEquals(0, llamadas.get());
    }

    @Test void distingueCredencialesRechazadasDeUnaCaidaDeRed() {
        estado.set(401);
        var cliente = new TokenServicio(url, "reportes", SECRETO, new RestTemplate());
        var error = assertThrows(ResponseStatusException.class, cliente::obtener);
        assertTrue(error.getReason().contains("AUTH_REPORTES_SECRET"));
        assertFalse(error.getReason().contains(SECRETO));
    }

    @Test void indicaQueRevisarSiAutenticacionNoEstaDisponible() {
        estado.set(503);
        var cliente = new TokenServicio(url, "reportes", SECRETO, new RestTemplate());
        var error = assertThrows(ResponseStatusException.class, cliente::obtener);
        assertTrue(error.getReason().contains("AUTH_BASE_URL"));
        assertFalse(error.getReason().contains(SECRETO));
    }
}
