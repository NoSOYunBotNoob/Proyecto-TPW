package eventoitch.reportes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

class ClientesFeignContratoTests {

	@Test
	void clientesDeclaranServicioYRutasEsperadas() throws Exception {
		contrato(EventoClient.class, "listar", "/api/evento");
		contrato(CategoriaClient.class, "listar", "/api/categoria");
		contrato(InscripcionClient.class, "listar", "/api/inscripciones",
				Long.class, Long.class, String.class, Long.class, Integer.class, Integer.class);
		contrato(AsistenciaClient.class, "listar", "/api/asistencia");
		contrato(UsuarioClient.class, "obtenerInterno", "/api/usuarios/internal/{id}",
				Long.class);
		contrato(EspacioClient.class, "listar", "/api/espacio");
		contrato(AgendaClient.class, "listar", "/api/agenda", Long.class, Long.class,
				java.time.LocalDate.class, java.time.LocalDate.class, Integer.class, Integer.class);
	}

	private void contrato(Class<?> cliente, String metodo, String ruta,
			Class<?>... parametros) throws Exception {
		FeignClient feign = cliente.getAnnotation(FeignClient.class);
		assertNotNull(feign, cliente.getSimpleName() + " debe ser FeignClient");
		Method operacion = cliente.getMethod(metodo, parametros);
		GetMapping get = operacion.getAnnotation(GetMapping.class);
		assertNotNull(get, metodo + " debe usar GET");
		assertEquals(ruta, get.value()[0]);
	}
}
