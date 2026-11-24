package com.eventoitch;

import com.eventoitchagenda.client.ConsultaRemota;
import com.eventoitchagenda.client.EventoApi;
import com.eventoitchagenda.client.EventoClient;
import com.eventoitchagenda.exception.ApiException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = EventoClientHttpTest.Config.class)
class EventoClientHttpTest {
    private static final String EVENTO = """
        {"id":7,"titulo":"Taller de Java","espacioId":3,"estatus":true,"estado":"CANCELADO","cupoMaximo":30}
        """;

    private static HttpServer servidor;

    @Autowired EventoClient eventos;
    @Autowired ConsultaRemota remoto;

    @DynamicPropertySource
    static void configurarUrl(DynamicPropertyRegistry propiedades) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/evento", intercambio -> {
            String cuerpo = switch (intercambio.getRequestURI().getPath()) {
                case "/api/evento" -> "[" + EVENTO + "]";
                case "/api/evento/7" -> EVENTO;
                default -> null;
            };
            try (intercambio) {
                if (cuerpo == null || !"GET".equals(intercambio.getRequestMethod())) {
                    intercambio.sendResponseHeaders(404, -1);
                    return;
                }
                byte[] json = cuerpo.getBytes(StandardCharsets.UTF_8);
                intercambio.getResponseHeaders().set("Content-Type", "application/json");
                intercambio.sendResponseHeaders(200, json.length);
                intercambio.getResponseBody().write(json);
            }
        });
        servidor.start();
        propiedades.add("microservicios.eventos.url", () -> "http://127.0.0.1:" + servidor.getAddress().getPort());
    }

    @AfterAll
    static void detenerServidor() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @Test
    void consultaDetalleYListadoConElContratoDeEventos() {
        var evento = eventos.obtener(7L);
        assertEquals(7L, evento.id());
        assertEquals(3L, evento.espacioId());
        assertEquals("Taller de Java", evento.nombre());
        assertEquals(Boolean.FALSE, evento.activo());
        assertEquals(java.util.List.of(evento), eventos.listar());
    }

    @Test
    void traduceEventoNoEncontrado() {
        var error = assertThrows(ApiException.class,
            () -> remoto.consultar("Eventos", () -> eventos.obtener(99L)));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatus());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableFeignClients(clients = EventoApi.class)
    @Import({EventoClient.class, ConsultaRemota.class})
    @ImportAutoConfiguration({FeignAutoConfiguration.class, HttpMessageConvertersAutoConfiguration.class,
        JacksonAutoConfiguration.class})
    static class Config {}
}
