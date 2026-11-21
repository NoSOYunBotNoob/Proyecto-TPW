package com.eventoitch.notificaciones;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties={"eureka.client.enabled=false","spring.datasource.url=jdbc:h2:mem:notificaciones_contexto;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","spring.mail.host=localhost","app.correo.automatico=false"})
class EventoitchNotificacionesApplicationTests {

	@Test
	void contextLoads() {
	}

}

