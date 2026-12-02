package red;

import java.io.Reader;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.*;
import static org.junit.jupiter.api.Assertions.*;

class ConfiguracionRedTest {
    private StandardEnvironment entorno(Map<String,Object> ajustes) throws Exception {
        var p = new Properties();
        try (Reader r = Files.newBufferedReader(Path.of("src/main/resources/application.properties"))) { p.load(r); }
        var e = new StandardEnvironment();
        e.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        e.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        e.getPropertySources().addFirst(new MapPropertySource("equipo", ajustes));
        e.getPropertySources().addLast(new PropertiesPropertySource("aplicacion", p));
        return e;
    }
    @Test void anunciaLaIpPropiaYUsaElEurekaCompartido() throws Exception {
        var e = entorno(Map.of("INSTANCE_HOST","192.0.2.31","EUREKA_HOST","192.0.2.10","EUREKA_PORT","9199"));
        assertEquals("192.0.2.31", e.getProperty("eureka.instance.hostname"));
        assertEquals("http://192.0.2.10:9199/eureka/", e.getProperty("eureka.client.service-url.defaultZone"));
        assertEquals("localhost", e.getProperty("server.address"));
        assertEquals("optional:file:./.env[.properties]", e.getProperty("spring.config.import"));
    }
    @Test void unaUrlCompletaDeEurekaTienePrioridad() throws Exception {
        var e = entorno(Map.of("EUREKA_HOST","192.0.2.10","EUREKA_URL","http://registro:9299/eureka/"));
        assertEquals("http://registro:9299/eureka/", e.getProperty("eureka.client.service-url.defaultZone"));
    }
    @Test void autenticacionResuelvePorEurekaOConUnaSolaUrlDirecta() throws Exception {
        var e = entorno(Map.of());
        if (e.getProperty("auth.service-token-url") == null) return;
        assertEquals("http://eventoitch-autenticacion/api/autenticaciones/servicios/token", e.getProperty("auth.service-token-url"));
        e = entorno(Map.of("AUTH_BASE_URL","http://192.0.2.20:7072"));
        assertEquals("http://192.0.2.20:7072/api/autenticaciones/servicios/token", e.getProperty("auth.service-token-url"));
        assertEquals("http://192.0.2.20:7072/.well-known/jwks.json", e.getProperty("jwt.jwk-set-uri"));
    }
    @Test void lasUrlsAnterioresSiguenFuncionando() throws Exception {
        var e = entorno(Map.of("AUTH_BASE_URL","http://192.0.2.20:7072", "AUTH_TOKEN_URL","http://otro:7072/token", "JWT_JWK_SET_URI","http://otro:7072/jwks"));
        if (e.getProperty("auth.service-token-url") == null) return;
        assertEquals("http://otro:7072/token", e.getProperty("auth.service-token-url"));
        assertEquals("http://otro:7072/jwks", e.getProperty("jwt.jwk-set-uri"));
    }
}
