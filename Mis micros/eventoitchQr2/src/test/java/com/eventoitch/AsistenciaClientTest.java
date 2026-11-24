package com.eventoitch;

import com.eventoitchqr.client.AsistenciaApi;
import com.eventoitchqr.client.AsistenciaClient;
import feign.Client;
import feign.Request;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AsistenciaClientTest.Config.class)
class AsistenciaClientTest {
    private static final LocalDate FECHA = LocalDate.of(2026, 11, 8);
    private static final LocalDateTime ENTRADA = FECHA.atTime(10, 0);
    private static final String REGISTRO = """
        {"id":10,"idInscripcion":16,"idEvento":5,"idEstudiante":2,"fechaAsistencia":"2026-11-08",
         "fechaHoraEntrada":"2026-11-08T10:00:00","metodoValidacion":"QR","asistio":true,"estatus":1,"sesionId":7}
        """;

    @Autowired AsistenciaClient asistencias;

    @Test
    void registraYRecuperaLaConfirmacionExistenteCuandoElPostDevuelveConflicto() {
        var primera = asistencias.registrar(new AsistenciaClient.Solicitud(16L, 5L, 2L, FECHA, "QR", ENTRADA,7L));
        var repetida = asistencias.registrar(new AsistenciaClient.Solicitud(16L, 5L, 2L, FECHA, "QR", ENTRADA.plusMinutes(5),7L));

        assertTrue(primera.registradaAhora());
        assertFalse(repetida.registradaAhora());
        assertEquals(primera.id(), repetida.id());
        assertEquals(ENTRADA, repetida.fechaHoraEntrada());
    }

    @Test
    void conservaElConflictoSiNoHayAsistenciaConfirmadaParaLaInscripcion() {
        var solicitud = new AsistenciaClient.Solicitud(17L, 5L, 2L, FECHA, "QR", ENTRADA.plusMinutes(5),7L);
        assertThrows(feign.FeignException.Conflict.class, () -> asistencias.registrar(solicitud));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableFeignClients(clients = AsistenciaApi.class)
    @Import(AsistenciaClient.class)
    @ImportAutoConfiguration({FeignAutoConfiguration.class, HttpMessageConvertersAutoConfiguration.class,
        JacksonAutoConfiguration.class})
    static class Config {
        @Bean
        Client asistenciaTransport(JsonMapper mapper) {
            return (peticion, opciones) -> {
                if (peticion.httpMethod() == Request.HttpMethod.POST
                    && peticion.url().endsWith("/api/asistencia")) {
                    var cuerpo = mapper.readTree(peticion.body());
                    assertEquals(7L,cuerpo.get("sesionId").asLong());
                    assertEquals(5L, cuerpo.get("idEvento").asLong());
                    assertEquals(2L, cuerpo.get("idEstudiante").asLong());
                    assertEquals(FECHA.toString(), cuerpo.get("fechaAsistencia").asString());
                    assertEquals("QR", cuerpo.get("metodoValidacion").asString());
                    assertTrue(cuerpo.get("asistio").asBoolean());
                    if (ENTRADA.equals(LocalDateTime.parse(cuerpo.get("fechaHoraEntrada").asString()))) {
                        assertEquals(16L, cuerpo.get("idInscripcion").asLong());
                        return responder(peticion, 201, REGISTRO);
                    }
                    return responder(peticion, 409, "{}");
                }
                assertEquals(Request.HttpMethod.GET, peticion.httpMethod());
                assertTrue(peticion.url().endsWith("/api/asistencia/evento/5/estudiante/2"));
                return responder(peticion, 200, "[" + REGISTRO + "]");
            };
        }

        private static Response responder(Request peticion, int estado, String cuerpo) {
            return Response.builder().request(peticion).status(estado)
                .headers(Map.of("Content-Type", List.of("application/json")))
                .body(cuerpo, StandardCharsets.UTF_8).build();
        }
    }
}
