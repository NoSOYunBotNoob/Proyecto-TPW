package com.eventoitch;

import com.eventoitchagenda.client.CoordinacionAgendaClient;
import com.eventoitchagenda.dto.SesionAgendaRequestDto;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.cloud.openfeign.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes=CoordinacionTimeoutHttpTest.Config.class)
class CoordinacionTimeoutHttpTest {
 static HttpServer servidor;
 @Autowired CoordinacionAgendaClient client;
 @Autowired FeignClientProperties properties;
 @DynamicPropertySource static void url(DynamicPropertyRegistry registry) throws Exception {
  servidor=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  servidor.createContext("/",exchange->{
   try(exchange){
    try{Thread.sleep(5500);}catch(InterruptedException ex){Thread.currentThread().interrupt();return;}
    var body="""
      {"id":30,"agendaId":20,"eventoId":8,"espacioId":4,"fechaOriginal":"2026-12-01",
       "fecha":"2026-12-01","horaInicio":"13:00:00","horaFin":"15:00:00",
       "estadoDisponibilidad":"RESERVADO","modificada":false,"revision":0}
      """.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type","application/json");
    exchange.sendResponseHeaders(200,body.length);exchange.getResponseBody().write(body);
   }
  });
  servidor.start();
  registry.add("microservicios.inscripciones.url",()->"http://127.0.0.1:"+servidor.getAddress().getPort());
 }
 @AfterAll static void cerrar(){servidor.stop(0);}
 @Test void permiteCoordinacionMayorAlLimiteAnteriorSinCambiarElTimeoutGeneral(){
  assertEquals(25000,properties.getConfig().get("coordinacionAgenda").getReadTimeout());
  assertEquals(5000,properties.getConfig().get("default").getReadTimeout());
  var result=client.reprogramar(20L,"2026-12-01",new SesionAgendaRequestDto(LocalDate.of(2026,12,1),LocalTime.of(13,0),LocalTime.of(15,0),EstadoDisponibilidad.RESERVADO));
  assertEquals(30L,result.id());
 }
 @Configuration(proxyBeanMethods=false)
 @EnableFeignClients(clients=CoordinacionAgendaClient.class)
 @ImportAutoConfiguration({FeignAutoConfiguration.class,HttpMessageConvertersAutoConfiguration.class,JacksonAutoConfiguration.class})
 static class Config {}
}
