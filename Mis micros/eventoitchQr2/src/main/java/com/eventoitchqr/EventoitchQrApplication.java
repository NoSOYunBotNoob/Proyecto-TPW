package com.eventoitchqr;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableFeignClients
public class EventoitchQrApplication {
    public static void main(String[] args) {
        SpringApplication.run(EventoitchQrApplication.class, args);
    }
    @Bean
    Clock qrClock(@Value("${app.qr.zona-horaria:America/Mexico_City}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
