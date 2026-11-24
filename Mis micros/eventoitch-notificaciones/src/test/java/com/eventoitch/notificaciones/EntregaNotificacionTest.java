package com.eventoitch.notificaciones;

import com.eventoitch.notificaciones.dto.EntregaRequest;
import com.eventoitch.notificaciones.model.TipoNotificacion;
import com.eventoitch.notificaciones.repository.*;
import com.eventoitch.notificaciones.service.*;
import java.time.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties={"eureka.client.enabled=false","spring.datasource.url=jdbc:h2:mem:notificaciones_entregas;MODE=MySQL;LOCK_TIMEOUT=15000","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","spring.mail.host=localhost","app.correo.automatico=false"})
class EntregaNotificacionTest {
    @Autowired EntregaNotificacionService servicio;
    @Autowired NotificacionService avisos;
    @Autowired NotificacionRepository repository;
    @Autowired TipoNotificacionRepository tipos;
    @Autowired PlatformTransactionManager manager;
    @MockitoBean UsuarioCorreo usuarios;
    @MockitoBean CorreoService correo;

    @BeforeEach void preparar() {
        repository.deleteAll();tipos.deleteAll();
        var tipo=new TipoNotificacion();tipo.setNombre("CLIMA");tipo.setDescripcion("Alertas");
        tipos.saveAndFlush(tipo);
        when(usuarios.obtener(7L)).thenReturn("prueba@example.invalid");
    }
    EntregaRequest solicitud(String clave,boolean correo) {
        return new EntregaRequest(clave,7L,"Sesion pospuesta","La sesion del lunes esta pospuesta","CLIMA",1L,2L,3L,correo);
    }
    PublicadorCorreo publicador(boolean configurado) {
        return new PublicadorCorreo(repository,usuarios,correo,manager,configurado?"smtp.test":"",configurado?"prueba@example.invalid":"");
    }

    @Test void reintentarEntregaNoDuplicaElAviso() {
        var primera=servicio.entregar(solicitud("misma",false));
        var segunda=servicio.entregar(solicitud("misma",false));
        assertEquals(primera.getId(),segunda.getId());
        assertEquals(1,repository.count());
    }

    @Test void unaClaveNoSePuedeUsarParaOtroMensaje() {
        servicio.entregar(solicitud("conflicto",false));
        var otra=new EntregaRequest("conflicto",7L,"Otro","Cambio distinto","CLIMA",1L,2L,3L,false);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->servicio.entregar(otra)).getStatusCode().value());
    }

    @Test void dosEntregasConcurrentesConservanUnSoloRegistro() throws Exception {
        var inicio=new CountDownLatch(1);
        var executor=Executors.newFixedThreadPool(2);
        try {
            var una=executor.submit(()->{inicio.await();return servicio.entregar(solicitud("concurrente",false));});
            var otra=executor.submit(()->{inicio.await();return servicio.entregar(solicitud("concurrente",false));});
            inicio.countDown();
            assertEquals(una.get(10,TimeUnit.SECONDS).getId(),otra.get(10,TimeUnit.SECONDS).getId());
            assertEquals(1,repository.count());
        } finally { executor.shutdownNow(); }
    }

    @Test void smtpSinConfigurarConservaElAvisoYElCorreoPendiente() {
        var n=servicio.entregar(solicitud("sin-smtp",true));
        publicador(false).procesar(n.getId());
        assertEquals("PENDIENTE",repository.findById(n.getId()).orElseThrow().correoEstado);
        assertEquals(1,avisos.obtenerPorUsuario(7L).size());
        verifyNoInteractions(correo);
    }

    @Test void unaEntregaConfirmadaNoSeVuelveAEnviar() {
        var n=servicio.entregar(solicitud("correo",true));
        var worker=publicador(true);
        worker.procesar(n.getId());worker.procesar(n.getId());
        assertEquals("ENVIADO",repository.findById(n.getId()).orElseThrow().correoEstado);
        verify(correo,times(1)).enviarCorreo(any(),eq("prueba@example.invalid"));
    }

    @Test void falloSmtpInciertoRequiereReintentoExplicito() {
        var n=servicio.entregar(solicitud("incierta",true));
        doThrow(new IllegalStateException("Respuesta perdida")).when(correo).enviarCorreo(any(),anyString());
        var worker=publicador(true);
        worker.procesar(n.getId());worker.procesar(n.getId());
        assertEquals("INCIERTO",repository.findById(n.getId()).orElseThrow().correoEstado);
        verify(correo,times(1)).enviarCorreo(any(),anyString());
        assertThrows(ResponseStatusException.class,()->servicio.solicitarCorreo(n.getId(),null,false));
        doNothing().when(correo).enviarCorreo(any(),anyString());
        servicio.solicitarCorreo(n.getId(),null,true);
        worker.procesar(n.getId());
        assertEquals("ENVIADO",repository.findById(n.getId()).orElseThrow().correoEstado);
    }

    @Test void eliminarUnAvisoNoPermiteRecrearloConLaMismaClave() {
        var n=servicio.entregar(solicitud("borrada",false));
        avisos.eliminar(n.getId());
        servicio.entregar(solicitud("borrada",false));
        assertEquals(1,repository.count());
        assertTrue(avisos.obtenerPorUsuario(7L).isEmpty());
    }
}

