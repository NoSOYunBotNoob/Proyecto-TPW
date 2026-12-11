package com.eventoitchagenda.service.implement;
import com.eventoitchagenda.client.QrClient;
import com.eventoitchagenda.repository.SolicitudQrRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
@ConditionalOnProperty(name="app.qr.automatico", havingValue="true", matchIfMissing = true)
public class PublicadorQr {
    private final QrClient client;
    private final SolicitudQrRepository pendientes;
    @Scheduled(fixedDelayString="${app.qr.intervalo-ms:5000}", initialDelayString="${app.qr.intervalo-ms:5000}")
    public void publicar() {
        for (var solicitud:pendientes.findTop10ByCompletadaFalseOrderByIdAsc()) {
            try { client.generar(solicitud.getEventoId());
                solicitud.setCompletada(true);
                solicitud.setUltimoError(null);
            }
            catch (RuntimeException ex) { solicitud.setUltimoError(ex.getClass().getSimpleName()); }
            solicitud.setIntentos(solicitud.getIntentos()+1);
            try { pendientes.saveAndFlush(solicitud); }catch (org.springframework.dao.OptimisticLockingFailureException concurrente) {/* Otra instancia proceso la misma solicitud. */}
        }
    }
}
