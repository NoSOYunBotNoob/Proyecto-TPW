package com.eventoitch.clima;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties={"eureka.client.enabled=false","spring.datasource.url=jdbc:h2:mem:clima_test;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop"})
class EventoitchClimaApplicationTests {

	@Test
	void contextLoads() {
	}

}

