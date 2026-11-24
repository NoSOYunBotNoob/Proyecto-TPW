package com.eventoitch.clima;

import com.eventoitch.clima.dto.EvaluarSesionRequest;
import com.eventoitch.clima.repository.EvaluacionSesionRepository;
import com.eventoitch.clima.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties={"eureka.client.enabled=false","spring.datasource.url=jdbc:h2:mem:clima_test;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop"})
class EvaluacionSesionTest {
    @Autowired EvaluacionSesionService servicio;
    @Autowired EvaluacionSesionRepository repository;
    @MockitoBean PronosticoSesionClient proveedor;
    final LocalDate dia=LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(1);

    @BeforeEach void limpiar() { repository.deleteAll(); }
    EvaluarSesionRequest solicitud(String clave) {
        return new EvaluarSesionRequest(clave,1L,2L,0L,dia.atTime(10,30),dia.atTime(12,0),
            "America/Mexico_City",new BigDecimal("17.55"),new BigDecimal("-99.50"));
    }
    PronosticoSesionClient.Hora hora(int hora,double lluvia,double viento,int codigo) {
        return new PronosticoSesionClient.Hora(dia.atTime(hora,0).toString(),lluvia,viento,codigo);
    }

    @Test void evaluaTodasLasHorasDeLaSesionYExcluyeElFinal() {
        when(proveedor.consultar(any())).thenReturn(List.of(hora(10,10,5,0),hora(11,75,5,0),hora(12,100,100,99)));
        var resultado=servicio.evaluar(solicitud("sesion-1"));
        assertTrue(resultado.riesgo);
        assertEquals(75,resultado.probabilidadMaxima);
        assertEquals(5,resultado.vientoMaximo);
        assertEquals(2L,resultado.sesionId);
        assertTrue(resultado.validaHasta.isAfter(resultado.evaluadaEn));
    }

    @Test void detectaTormentaAunqueLaProbabilidadDeLluviaSeaBaja() {
        when(proveedor.consultar(any())).thenReturn(List.of(hora(10,5,5,95),hora(11,5,5,0)));
        assertTrue(servicio.evaluar(solicitud("tormenta")).riesgo);
    }

    @Test void noConvierteUnaHoraSinDatosEnBuenTiempo() {
        when(proveedor.consultar(any())).thenReturn(List.of(hora(10,0,0,0)));
        assertEquals(503,assertThrows(ResponseStatusException.class,()->servicio.evaluar(solicitud("incompleta"))).getStatusCode().value());
        assertEquals(0,repository.count());
    }

    @Test void unaClaveRepetidaRecuperaLaMismaEvaluacion() {
        when(proveedor.consultar(any())).thenReturn(List.of(hora(10,0,0,0),hora(11,0,0,0)));
        var primera=servicio.evaluar(solicitud("repetida"));
        var segunda=servicio.evaluar(solicitud("repetida"));
        assertEquals(primera.id,segunda.id);
        assertFalse(segunda.riesgo);
        verify(proveedor,times(1)).consultar(any());
    }

    @Test void rechazaReusarLaClaveParaOtroHorario() {
        when(proveedor.consultar(any())).thenReturn(List.of(hora(10,0,0,0),hora(11,0,0,0)));
        servicio.evaluar(solicitud("reutilizada"));
        var original=solicitud("reutilizada");
        var otra=new EvaluarSesionRequest(original.clave(),1L,2L,1L,original.inicio(),original.fin(),
            original.zonaHoraria(),original.latitud(),original.longitud());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->servicio.evaluar(otra)).getStatusCode().value());
    }

    @Test void fueraDelHorizonteNoConsultaAlProveedor() {
        var original=solicitud("lejana");
        var otra=new EvaluarSesionRequest(original.clave(),1L,2L,0L,original.inicio().plusDays(20),original.fin().plusDays(20),
            original.zonaHoraria(),original.latitud(),original.longitud());
        assertEquals(422,assertThrows(ResponseStatusException.class,()->servicio.evaluar(otra)).getStatusCode().value());
        verifyNoInteractions(proveedor);
    }
}

