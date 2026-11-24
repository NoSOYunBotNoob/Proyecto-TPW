package com.eventoitch;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:inscripciones;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop", "eureka.client.enabled=false"
})
@org.springframework.security.test.context.support.WithMockUser(roles="ADMIN")
class EventoitchIncripcionesApplicationTests {
    @org.springframework.beans.factory.annotation.Autowired
    org.springframework.web.context.WebApplicationContext context;

    @Test void rechazaIdsInvalidosDesdeHttp() throws Exception {
        org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).build()
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/inscripciones")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"agendaId\":0,\"estudianteId\":-1}"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.errores.agendaId").exists());
    }
    @Test void inscripcionInexistenteDesdeHttp() throws Exception {
        org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).build()
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/inscripciones/999"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
    }
    @Test void rechazaEstadoInvalidoDesdeHttp() throws Exception {
        org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).build()
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/inscripciones")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"eventoId\":1,\"estudianteId\":2,\"estado\":\"OTRO\"}"))
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
    }

	@Test
	void contextLoads() {
	}

}

