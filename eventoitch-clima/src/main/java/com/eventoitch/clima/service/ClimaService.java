
package com.eventoitch.clima.service;
import com.eventoitch.clima.client.EventoClient;
import com.eventoitch.clima.security.Identidad;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.eventoitch.clima.model.CondicionClimatica;
import com.eventoitch.clima.model.ConsultaClima;
import com.eventoitch.clima.repository.CondicionClimaticaRepository;
import com.eventoitch.clima.repository.ConsultaClimaRepository;

@Service
public class ClimaService {
    private final EventoClient eventosAcceso;

    private final OpenMeteoService openMeteoService;
    private final ConsultaClimaRepository consultaRepository;
    private final CondicionClimaticaRepository condicionRepository;

    public ClimaService(
            OpenMeteoService openMeteoService,
            ConsultaClimaRepository consultaRepository,
            CondicionClimaticaRepository condicionRepository, EventoClient eventosAcceso) {
        this.eventosAcceso = eventosAcceso;

        this.openMeteoService = openMeteoService;
        this.consultaRepository = consultaRepository;
        this.condicionRepository = condicionRepository;
    }

    @Transactional
    public ConsultaClima consultarYGuardar(Long eventoId) {

        OpenMeteoService.ClimaActual clima =
                openMeteoService.consultarClima();

        String codigo = String.valueOf(clima.codigoClimatico());

        CondicionClimatica condicion = condicionRepository
                .findByCodigoExterno(codigo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "El proveedor devolvio un codigo meteorologico sin catalogar: "
                                + codigo));

        boolean alerta = calcularAlerta(
                clima.probabilidadLluvia(),
                clima.velocidadViento(),
                clima.codigoClimatico()
        );

        ConsultaClima consulta = new ConsultaClima();

        consulta.setEventoId(eventoId);
        consulta.setCiudad(clima.ciudad());
        consulta.setLatitud(clima.latitud());
        consulta.setLongitud(clima.longitud());
        consulta.setTemperatura(clima.temperatura());
        consulta.setProbabilidadLluvia(clima.probabilidadLluvia());
        consulta.setVelocidadViento(clima.velocidadViento());
        consulta.setCondicionClimatica(condicion);
        consulta.setAlertaRiesgo(alerta);

        return consultaRepository.save(consulta);
    }

    private boolean calcularAlerta(
            BigDecimal probabilidadLluvia,
            BigDecimal velocidadViento,
            Integer codigoClimatico) {

        boolean lluviaIntensa =
                probabilidadLluvia.compareTo(new BigDecimal("70")) >= 0;

        boolean vientoFuerte =
                velocidadViento.compareTo(new BigDecimal("50")) >= 0;

        boolean tormenta =
                codigoClimatico == 95
                || codigoClimatico == 96
                || codigoClimatico == 97
                || codigoClimatico == 99;

        return lluviaIntensa || vientoFuerte || tormenta;
    }

    @Transactional(readOnly = true)
    public List<ConsultaClima> obtenerHistorial() {
        return consultaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ConsultaClima> obtenerPorEvento(Long eventoId) {
        return consultaRepository.findByEventoId(eventoId);
    }

    @Transactional(readOnly = true)
    public List<ConsultaClima> obtenerAlertas() {
        return consultaRepository.findByAlertaRiesgoTrue();
    }

    @Transactional(readOnly = true)
    public ConsultaClima obtenerPorId(Long id) {
        return consultaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe una consulta climática con ID: " + id));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!consultaRepository.existsById(id)) {
            throw new IllegalArgumentException(
                    "No existe una consulta climática con ID: " + id);
        }

        consultaRepository.deleteById(id);
    }


    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador() || Identidad.organizador()) { return true; }
        if (eventoId == null) { return false; }
        try {
            EventoClient.AccesoEvento evento = eventosAcceso.accesoEvento(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (feign.FeignException.NotFound ex) {
            return false;
        } catch (feign.FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeConsultarClima(Long id) {
        if (Identidad.administrador() || Identidad.organizador()) { return true; }
        return id != null && consultaRepository.findById(id)
                .map(fila -> puedeGestionarEvento(fila.getEventoId())).orElse(false);
    }

    public void validarSolicitudClima(Long eventoId) {
        if (Identidad.interno() || Identidad.administrador() || Identidad.organizador()) { return; }
        if (eventoId == null || !puedeGestionarEvento(eventoId)) {
            throw new org.springframework.security.access.AccessDeniedException("Evento fuera del alcance del solicitante");
        }
    }

    public List<ConsultaClima> filtrarConsultasClima(List<ConsultaClima> filas) {
        if (Identidad.interno() || Identidad.administrador() || Identidad.organizador()) { return filas; }
        java.util.Map<Long, Boolean> eventos = new java.util.HashMap<>();
        return filas.stream().filter(fila -> fila.getEventoId() != null
                && eventos.computeIfAbsent(fila.getEventoId(), this::puedeGestionarEvento)).toList();
    }

}
