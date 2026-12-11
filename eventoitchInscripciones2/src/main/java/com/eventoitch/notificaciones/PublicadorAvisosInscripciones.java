package com.eventoitch.notificaciones;
import java.time.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
@Component
@ConditionalOnProperty(name="app.notificaciones.automatico", havingValue="true", matchIfMissing = true)
public class PublicadorAvisosInscripciones {
    private final AvisoInscripcionRepository repository;
    private final NotificacionesClient client;
    private final TransactionTemplate tx;
    public PublicadorAvisosInscripciones(AvisoInscripcionRepository repository, NotificacionesClient client,
        PlatformTransactionManager manager) {
        this.repository = repository;
        this.client = client;
        this.tx = new TransactionTemplate(manager);
    }
    @Scheduled(fixedDelayString="${app.notificaciones.intervalo-ms:5000}", initialDelayString="${app.notificaciones.intervalo-ms:5000}")
    public void publicar() {
        for (Long id : repository.pendientes(ahora(), PageRequest.of(0, 20))) procesar(id);
    }
    public void procesar(Long id) {
        tx.executeWithoutResult(status -> {
            var aviso = repository.bloquear(id).orElseThrow();
            if (aviso.completado || aviso.proximoIntento.isAfter(ahora())) return;
            try {
                var solicitud = new NotificacionesClient.Solicitud(aviso.clave, aviso.usuarioId, aviso.titulo, aviso.mensaje,
                    "EVENTO", aviso.eventoId, aviso.agendaId, null, aviso.correo);
                var respuesta = client.entregar(solicitud);
                if (respuesta == null || respuesta.id() == null || !aviso.clave.equals(respuesta.claveIdempotencia()))
                    throw new IllegalStateException("Respuesta incompatible de Notificaciones");
                aviso.completado = true;
                aviso.ultimoError = null;
            } catch (RuntimeException ex) {
                aviso.intentos++;
                aviso.ultimoError = ex.getClass().getSimpleName();
                aviso.proximoIntento = ahora().plusSeconds(Math.min(3600L, 5L*(1L<<Math.min(9, aviso.intentos))));
            }
        });
    }
    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
}
