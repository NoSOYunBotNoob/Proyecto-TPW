package com.eventoitchagenda.service.implement;

import com.eventoitchagenda.client.EventoApi;
import com.eventoitchagenda.entity.SolicitudEstadoEvento;
import com.eventoitchagenda.repository.SolicitudEstadoEventoRepository;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SincronizadorEstadoEvento {
    private final SolicitudEstadoEventoRepository pendientes;
    private final EventoApi eventos;
    private final ApplicationEventPublisher publicador;
    private final TransactionTemplate tx;

    public SincronizadorEstadoEvento(SolicitudEstadoEventoRepository pendientes, EventoApi eventos,
        ApplicationEventPublisher publicador, PlatformTransactionManager manager) {
        this.pendientes = pendientes;
        this.eventos = eventos;
        this.publicador = publicador;
        tx = new TransactionTemplate(manager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Long eventoId, String estado) {
        if (!"REPROGRAMADO".equals(estado) && !"CANCELADO".equals(estado))
            throw new IllegalArgumentException("Estado de confirmacion de Agenda invalido");
        pendientes.save(new SolicitudEstadoEvento(eventoId, estado));
        publicador.publishEvent(new CambioConfirmado(eventoId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarSede(Long eventoId, Long espacioId, Long espacioAnteriorId) {
        pendientes.save(new SolicitudEstadoEvento(eventoId, espacioId, espacioAnteriorId));
        publicador.publishEvent(new CambioConfirmado(eventoId));
    }

    public boolean tienePendientes(Long eventoId) {
        return pendientes.existsByEventoIdAndCompletadaFalse(eventoId);
    }

    public boolean tieneTrasladoPendiente(Long eventoId) {
        return pendientes.existsByEventoIdAndCompletadaFalseAndEspacioIdIsNotNull(eventoId);
    }

    // Nunca se envia un cambio de Agenda que todavia pueda revertirse.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void confirmar(CambioConfirmado cambio) {
        publicar();
    }

    @Scheduled(fixedDelayString="${app.eventos.sincronizacion-intervalo-ms:5000}",
    initialDelayString="${app.eventos.sincronizacion-intervalo-ms:5000}")
        public void publicar() {
        try {
            var solicitudes = tx.execute(status -> pendientes.findTop10ByCompletadaFalseOrderByIdAsc());
            if (solicitudes == null) return;
            for (var solicitud:solicitudes) {
                tx.executeWithoutResult(status -> {
                    var actual = pendientes.bloquear(solicitud.getId()).orElse(null);
                    if (actual == null || actual.isCompletada()) return;
                    // Un reintento antiguo nunca debe sobreescribir una confirmacion posterior.
                    if (pendientes.existsByEventoIdAndCompletadaFalseAndIdLessThan(actual.getEventoId(), actual.getId())) return;
                    actual.setIntentos(actual.getIntentos()+1);
                    try {
                        var respuesta = actual.getEspacioId() == null
                            ? eventos.actualizarEstado(actual.getEventoId(), new EventoApi.CambioEstado(actual.getEstado()))
                            : eventos.actualizarSede(actual.getEventoId(), new EventoApi.CambioSede(actual.getEspacioId(), actual.getEspacioAnteriorId()));
                        if (respuesta == null || !Objects.equals(actual.getEventoId(), respuesta.id())
                            || (actual.getEspacioId() == null ? !actual.getEstado().equals(respuesta.estado())
                            : !actual.getEspacioId().equals(respuesta.espacioId()) || respuesta.esAlAireLibre() == null))
                            throw new IllegalStateException("Eventos no confirmo el estado solicitado");
                        actual.setCompletada(true);
                        actual.setUltimoError(null);
                    } catch (RuntimeException ex) {
                        actual.setUltimoError(ex.getClass().getSimpleName());
                    }
                    pendientes.saveAndFlush(actual);
                });
            }
        } catch (RuntimeException ex) {
            // Agenda ya confirmo: conservar la solicitud para el proximo ciclo.
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Sincronizacion de Eventos pendiente ({})", ex.getClass().getSimpleName());
        }
    }

    public record CambioConfirmado(Long eventoId) {}
}
