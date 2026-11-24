package com.eventoitchagenda.service.implement;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
@ConditionalOnProperty(name="app.clima.automatico",havingValue="true",matchIfMissing=true)
public class RevisionClimaProgramada {
    private final EvaluadorClimaAgenda service;
    public RevisionClimaProgramada(EvaluadorClimaAgenda service) { this.service=service; }
    @Scheduled(fixedDelayString="${app.clima.intervalo-ms:300000}",initialDelayString="${app.clima.intervalo-ms:60000}")
    public void revisar() { service.revisarProximas(); }
}
