package com.eventoitch.clima.service;
import java.util.HexFormat;
import com.eventoitch.clima.security.Identidad;

import com.eventoitch.clima.dto.EvaluarSesionRequest;
import com.eventoitch.clima.model.EvaluacionSesion;
import com.eventoitch.clima.repository.EvaluacionSesionRepository;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EvaluacionSesionService {
    private final ClimaService climaAcceso;
    private final PronosticoSesionClient proveedor;
    private final EvaluacionSesionRepository repository;
    private final TransactionTemplate tx;
    private final double limiteLluvia;
    private final double limiteViento;

    public EvaluacionSesionService(PronosticoSesionClient proveedor, EvaluacionSesionRepository repository,
        PlatformTransactionManager manager, @Value("${clima.riesgo.lluvia:70}") double limiteLluvia,
    @Value("${clima.riesgo.viento-kmh:50}") double limiteViento, ClimaService climaAcceso) {
        this.climaAcceso = climaAcceso;
        this.proveedor = proveedor;
        this.repository = repository;
        this.tx = new TransactionTemplate(manager);
        this.limiteLluvia = limiteLluvia;
        this.limiteViento = limiteViento;
    }

    public EvaluacionSesion evaluar(EvaluarSesionRequest solicitud) {
        ZoneId zona;
        try { zona = ZoneId.of(solicitud.zonaHoraria()); }
        catch (DateTimeException ex) { throw error(HttpStatus.BAD_REQUEST,"Zona horaria invalida"); }
        var ahora = LocalDateTime.now(zona);
        if (!solicitud.fin().isAfter(solicitud.inicio())
            || Duration.between(solicitud.inicio(), solicitud.fin()).compareTo(Duration.ofHours(24))>0
            || !solicitud.inicio().isAfter(ahora))
            throw error(HttpStatus.UNPROCESSABLE_ENTITY,"La evaluacion requiere una sesion futura de hasta 24 horas");
        if (solicitud.fin().minusNanos(1).toLocalDate().isAfter(ahora.toLocalDate().plusDays(15)))
            throw error(HttpStatus.UNPROCESSABLE_ENTITY,"La sesion excede el horizonte de 16 dias del pronostico");
        String huella = huella(solicitud.toString());
        var anterior = repository.findByClave(solicitud.clave());
        if (anterior.isPresent()) return verificar(anterior.get(), huella, ahora);

        var horas = proveedor.consultar(solicitud);
        var porHora = new HashMap<LocalDateTime, PronosticoSesionClient.Hora>();
        for (var hora : horas) {
            if (hora == null || hora.time() == null) continue;
            LocalDateTime momento;
            try { momento = LocalDateTime.parse(hora.time()); }
            catch (DateTimeException ex) { throw error(HttpStatus.SERVICE_UNAVAILABLE,"Fecha invalida en el pronostico"); }
            if (porHora.put(momento, hora) != null)
                throw error(HttpStatus.SERVICE_UNAVAILABLE,"El pronostico repite una hora");
        }
        double lluvia = 0;
        double viento = 0;
        boolean tormenta = false;
        for (var hora = solicitud.inicio().truncatedTo(ChronoUnit.HOURS);hora.isBefore(solicitud.fin());hora = hora.plusHours(1)) {
            var dato = porHora.get(hora);
            if (dato == null || dato.probabilidad() == null || dato.viento() == null || dato.codigo() == null
                || !Double.isFinite(dato.probabilidad()) || !Double.isFinite(dato.viento())
                || dato.probabilidad()<0 || dato.probabilidad()>100 || dato.viento()<0)
                throw error(HttpStatus.SERVICE_UNAVAILABLE,"Faltan datos para una hora de la sesion");
            lluvia = Math.max(lluvia, dato.probabilidad());
            viento = Math.max(viento, dato.viento());
            tormenta = tormenta || Set.of(95, 96, 97, 99).contains(dato.codigo());
        }
        var evaluacion = new EvaluacionSesion();
        evaluacion.clave = solicitud.clave();
        evaluacion.huella = huella;
        evaluacion.eventoId = solicitud.eventoId();
        evaluacion.sesionId = solicitud.sesionId();
        evaluacion.revision = solicitud.revision();
        evaluacion.inicio = solicitud.inicio();
        evaluacion.fin = solicitud.fin();
        evaluacion.zonaHoraria = solicitud.zonaHoraria();
        evaluacion.probabilidadMaxima = lluvia;
        evaluacion.vientoMaximo = viento;
        evaluacion.riesgo = lluvia >= limiteLluvia || viento >= limiteViento || tormenta;
        evaluacion.motivo="Probabilidad maxima "+lluvia+"%, viento maximo "+viento+" km/h, tormenta="+tormenta;
        evaluacion.evaluadaEn = ahora;
        evaluacion.validaHasta = ahora.plusMinutes(15);
        try {
            return tx.execute(status -> repository.saveAndFlush(evaluacion));
        } catch (DataIntegrityViolationException conflicto) {
            return repository.findByClave(solicitud.clave()).map(e -> verificar(e, huella, ahora))
                .orElseThrow(() -> conflicto);
        }
    }

    private EvaluacionSesion verificar(EvaluacionSesion evaluacion, String huella, LocalDateTime ahora) {
        if (!evaluacion.huella.equals(huella))
            throw error(HttpStatus.CONFLICT,"La clave ya identifica otra solicitud");
        if (!evaluacion.validaHasta.isAfter(ahora))
            throw error(HttpStatus.CONFLICT,"La evaluacion caduco; use una nueva clave");
        return evaluacion;
    }

    private String huella(String texto) {
        try {
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(texto.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }

    private ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }


    public boolean puedeConsultarEvaluacion(Long id) {
        if (Identidad.administrador() || Identidad.organizador()) { return true; }
        return id != null && repository.findById(id).map(fila -> climaAcceso.puedeGestionarEvento(fila.eventoId)).orElse(false);
    }

    public void validarSolicitudEvaluacion(EvaluarSesionRequest solicitud) {
        climaAcceso.validarSolicitudClima(solicitud.eventoId());
    }

}
