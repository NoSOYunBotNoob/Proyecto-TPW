package com.eventoitch.clima.config;

import com.eventoitch.clima.repository.CondicionClimaticaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Tabla WMO publicada en https://open-meteo.com/en/docs#weathervariables. */
@Component
    public class CatalogoCondicionesClimaticas implements CommandLineRunner {
    private final CondicionClimaticaRepository repository;

    public CatalogoCondicionesClimaticas(CondicionClimaticaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
        public void run(String... args) {
        String[][] condiciones = {
            {"0","Despejado"},
                {"1","Mayormente despejado"},
                {"2","Parcialmente nublado"},
                {"3","Cubierto"},
                {"45","Niebla"},
                {"48","Niebla con escarcha"},
                {"51","Llovizna ligera"},
                {"53","Llovizna moderada"},
                {"55","Llovizna densa"},
                {"56","Llovizna engelante ligera"},
                {"57","Llovizna engelante densa"},
                {"61","Lluvia ligera"},
                {"63","Lluvia moderada"},
                {"65","Lluvia intensa"},
                {"66","Lluvia engelante ligera"},
                {"67","Lluvia engelante intensa"},
                {"71","Nevada ligera"},
                {"73","Nevada moderada"},
                {"75","Nevada intensa"},
                {"77","Granos de nieve"},
                {"80","Chubascos ligeros"},
                {"81","Chubascos moderados"},
                {"82","Chubascos violentos"},
                {"85","Chubascos de nieve ligeros"},
                {"86","Chubascos de nieve intensos"},
                {"95","Tormenta"},
                {"96","Tormenta con granizo ligero"},
                {"97","Tormenta fuerte"},
                {"99","Tormenta con granizo intenso"}
        };
        for (String[] condicion:condiciones) {
            repository.insertarSiAusente(condicion[0], condicion[1],
                "Codigo WMO de Open-Meteo: "+condicion[0]);
        }
    }
}
