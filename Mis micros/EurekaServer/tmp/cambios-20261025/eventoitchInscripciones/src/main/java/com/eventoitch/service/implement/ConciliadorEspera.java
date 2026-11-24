package com.eventoitch.service.implement;

import com.eventoitch.repository.InscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name="app.espera.automatica",havingValue="true",matchIfMissing=true)
public class ConciliadorEspera {
    private static final Logger log = LoggerFactory.getLogger(ConciliadorEspera.class);
    private final InscripcionRepository repository;
    private final InscripcionServiceImp service;
    @Scheduled(fixedDelayString="${app.espera.intervalo-ms:10000}")
    public void procesar() {
        for (Long eventoId : repository.eventosConEspera()) {
            try { service.conciliar(eventoId); }
            catch (RuntimeException ex) { log.warn("Lista de espera del evento {} pendiente: {}",eventoId,ex.getMessage()); }
        }
    }
}

