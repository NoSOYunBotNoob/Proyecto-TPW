package com.eventoitch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
@org.springframework.cloud.openfeign.EnableFeignClients
public class EventoitchIncripcionesApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventoitchIncripcionesApplication.class, args);
	}

}

