package eventoitch.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.cloud.openfeign.EnableFeignClients
@SpringBootApplication
public class EventoitchUsuariosApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventoitchUsuariosApplication.class, args);
	}

}
