package com.eventoitch.notificaciones.config;

import com.eventoitch.notificaciones.repository.TipoNotificacionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Tipos funcionales utilizados por los publicadores de Agenda e Inscripciones. */
@Component
public class CatalogoTiposNotificacion implements CommandLineRunner {
    private final TipoNotificacionRepository repository;

    public CatalogoTiposNotificacion(TipoNotificacionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        repository.insertarSiAusente("EVENTO",
            "Avisos de programacion, sede, cancelacion e inscripciones de eventos");
        repository.insertarSiAusente("CLIMA",
            "Avisos por condiciones meteorologicas de las sesiones");
    }
}
