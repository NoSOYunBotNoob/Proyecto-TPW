package eventoitch.autenticacion;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties={"auth.admin.initialize=false","eureka.client.enabled=false","spring.datasource.url=jdbc:h2:mem:contexto;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","jwt.private-key-path=target/test-keys/private.pem","jwt.public-key-path=target/test-keys/public.pem"})
class EventoitchAutenticacionApplicationTests {

	@Test
	void contextLoads() {
	}

}

