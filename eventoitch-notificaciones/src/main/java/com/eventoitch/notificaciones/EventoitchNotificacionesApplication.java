package com.eventoitch.notificaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.scheduling.annotation.EnableScheduling
@org.springframework.cloud.openfeign.EnableFeignClients
@SpringBootApplication
public class EventoitchNotificacionesApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventoitchNotificacionesApplication.class, args);
	}

}


