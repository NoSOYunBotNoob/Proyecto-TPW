package com.eventoitch.clima;
import com.eventoitch.clima.dto.EvaluarSesionRequest;
import com.eventoitch.clima.service.PronosticoSesionClient;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PronosticoHttpTest {
    @Test void enviaElIntervaloLasCoordenadasYLasUnidadesCorrectas() throws Exception {
        var peticion=new AtomicReference<String>();
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/forecast",exchange -> {
            peticion.set(exchange.getRequestURI().getQuery());
            byte[] json="""
                {"hourly":{"time":["2026-11-20T10:00"],"precipitation_probability":[80],"wind_speed_10m":[12],"weather_code":[61]}}
                """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type","application/json");
            exchange.sendResponseHeaders(200,json.length);
            try(exchange){exchange.getResponseBody().write(json);}
        });
        server.start();
        try {
            var cliente=new PronosticoSesionClient("http://127.0.0.1:"+server.getAddress().getPort()+"/forecast");
            var solicitud=new EvaluarSesionRequest("http",1L,2L,0L,LocalDateTime.parse("2026-11-20T10:00"),LocalDateTime.parse("2026-11-20T11:00"),
                "America/Mexico_City",new BigDecimal("17.55"),new BigDecimal("-99.50"));
            var datos=cliente.consultar(solicitud);
            assertEquals(80,datos.getFirst().probabilidad());
            assertTrue(peticion.get().contains("start_date=2026-11-20"));
            assertTrue(peticion.get().contains("end_date=2026-11-20"));
            assertTrue(peticion.get().contains("wind_speed_unit=kmh"));
            assertTrue(peticion.get().contains("timezone=America/Mexico_City"));
        } finally { server.stop(0); }
    }
}
