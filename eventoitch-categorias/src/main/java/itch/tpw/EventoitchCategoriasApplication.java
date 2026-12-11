package itch.tpw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.cloud.openfeign.EnableFeignClients
@SpringBootApplication
public class EventoitchCategoriasApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventoitchCategoriasApplication.class, args);
	}

}
