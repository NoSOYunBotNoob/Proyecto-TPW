package com.eventoitchagenda;

import com.eventoitchagenda.client.ConsultaRemota;
import com.eventoitchagenda.exception.ApiException;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultaRemotaTest {
    final ConsultaRemota remoto = new ConsultaRemota();
    @Test void traduceTimeoutServicioCaidoYErroresHttp() {
        for (int codigo : new int[]{-1, 503, 504, 404, 500, 401}) {
            var fallo = mock(FeignException.class);
            when(fallo.status()).thenReturn(codigo);
            var ex = assertThrows(ApiException.class, () -> remoto.consultar("Eventos", () -> { throw fallo; }));
            var esperado = codigo == 404 ? HttpStatus.UNPROCESSABLE_ENTITY
                : codigo == -1 || codigo == 503 || codigo == 504 ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY;
            assertEquals(esperado, ex.getStatus());
        }
    }
    @Test void respuestaVaciaEsContratoInvalido() {
        assertEquals(HttpStatus.BAD_GATEWAY,
            assertThrows(ApiException.class, () -> remoto.consultar("Eventos", () -> null)).getStatus());
    }
}
