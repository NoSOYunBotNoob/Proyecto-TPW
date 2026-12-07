package eventoitch.autenticacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class EventoitchAutenticacionApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventoitchAutenticacionApplication.class, args);
	}

}
