package com.eventoitchagenda.service.implement;

import com.eventoitchagenda.client.*;
import com.eventoitchagenda.dto.SesionAgendaRequestDto;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.*;
import feign.FeignException;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.eventoitchagenda.exception.ApiException;

@Service
public class EvaluadorClimaAgenda {
    private static final ZoneId ZONA=ZoneId.of("America/Mexico_City");
    private final SesionAgendaRepository sesiones;
    private final AgendaRepository agendas;
    private final UbicacionClimaRepository ubicaciones;
    private final EvaluacionAgendaRepository evaluaciones;
    private final ContextoEventoClient eventos;
    private final ClimaClient clima;
    private final CoordinacionAgendaClient coordinacion;
    private final SincronizadorEstadoEvento estadosEvento;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final boolean posponer;
    private final int horizonte;
    public EvaluadorClimaAgenda(SesionAgendaRepository sesiones,AgendaRepository agendas,
            UbicacionClimaRepository ubicaciones,EvaluacionAgendaRepository evaluaciones,
            ContextoEventoClient eventos,ClimaClient clima,CoordinacionAgendaClient coordinacion,
            SincronizadorEstadoEvento estadosEvento,
            PlatformTransactionManager manager,@Value("${app.clima.posponer-automaticamente:true}") boolean posponer,
            @Value("${app.clima.horizonte-horas:24}") int horizonte) {
        this.sesiones=sesiones;this.agendas=agendas;this.ubicaciones=ubicaciones;this.evaluaciones=evaluaciones;
        this.eventos=eventos;this.clima=clima;this.coordinacion=coordinacion;
        this.estadosEvento=estadosEvento;
        this.tx=new TransactionTemplate(manager);this.clock=Clock.system(ZONA);
        this.posponer=posponer;this.horizonte=Math.max(1,Math.min(360,horizonte));
    }

    public EvaluacionAgenda evaluar(Long sesionId,boolean forzar) {
        var sesion=sesiones.findById(sesionId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Sesion inexistente"));
        var ahora=ahora();
        var inicio=sesion.getFecha().atTime(sesion.getHoraInicio());
        var fin=sesion.getFecha().atTime(sesion.getHoraFin());
        var agenda=agendas.findByIdAndEliminadoFalse(sesion.getAgendaId());
        if (estadosEvento.tieneTrasladoPendiente(sesion.getEventoId()))
            throw new ApiException(HttpStatus.CONFLICT,"La sede esta pendiente de confirmacion; reintente la evaluacion despues");
        if (sesion.isEliminado() || sesion.getEstadoDisponibilidad()!=EstadoDisponibilidad.RESERVADO
                || agenda.isEmpty() || agenda.get().getEstadoDisponibilidad()!=EstadoDisponibilidad.RESERVADO
                || !inicio.isAfter(ahora))
            throw new ApiException(HttpStatus.CONFLICT,"Solo se evalua una sesion futura reservada");
        var ubicacion=ubicaciones.findById(sesion.getEspacioId());
        String clave="sesion-"+sesionId+"-revision-"+sesion.getRevision()+"-ubicacion-"
            +ubicacion.map(u -> u.revision).orElse(-1L)+"-periodo-"+clock.instant().getEpochSecond()/600;
        var registro=obtenerRegistro(clave,sesion);
        if (Set.of("SIN_RIESGO","POSPUESTA","OBSOLETA","OMITIDA","ALERTA").contains(registro.estado)
                || (!forzar && registro.proximoIntento.isAfter(ahora))) return registro;
        try {
            var evento=eventos.historial(sesion.getEventoId());
            if (evento==null || !sesion.getEventoId().equals(evento.id()) || evento.esAlAireLibre()==null
                    || evento.estatus()==null || evento.estado()==null)
                throw new IllegalStateException("Evento incompleto");
            if (!evento.estatus() || Set.of("CANCELADO","FINALIZADO").contains(evento.estado())
                    || !evento.esAlAireLibre())
                return guardar(registro.id,"OMITIDA",null,null);
            if (ubicacion.isEmpty())
                return guardar(registro.id,"FALTA_UBICACION",null,"Configure las coordenadas del espacio");
            if (inicio.isAfter(ahora.plusHours(horizonte)))
                return guardar(registro.id,"FUERA_HORIZONTE",null,"La sesion se evaluara al entrar al horizonte configurado");
            var lugar=ubicacion.get();
            var respuesta=clima.evaluar(new ClimaClient.Solicitud(clave,sesion.getEventoId(),sesionId,
                sesion.getRevision(),inicio,fin,ZONA.getId(),lugar.latitud,lugar.longitud));
            if (respuesta==null || respuesta.id()==null || respuesta.riesgo()==null
                    || !sesionId.equals(respuesta.sesionId()) || !sesion.getEventoId().equals(respuesta.eventoId())
                    || !Objects.equals(sesion.getRevision(),respuesta.revision())
                    || !inicio.equals(respuesta.inicio()) || !fin.equals(respuesta.fin())
                    || !ZONA.getId().equals(respuesta.zonaHoraria()) || respuesta.validaHasta()==null
                    || !respuesta.validaHasta().isAfter(ahora()) || respuesta.evaluadaEn()==null
                    || respuesta.evaluadaEn().isAfter(ahora().plusMinutes(1)))
                throw new IllegalStateException("Evaluacion climatica incompatible o caducada");
            var actual=sesiones.findById(sesionId).orElseThrow();
            var ubicacionActual=ubicaciones.findById(sesion.getEspacioId());
            if (!Objects.equals(actual.getRevision(),sesion.getRevision()) || ubicacionActual.isEmpty()
                    || !Objects.equals(lugar.revision,ubicacionActual.get().revision))
                return guardar(registro.id,"OBSOLETA",respuesta.id(),null);
            if (!respuesta.riesgo()) return guardar(registro.id,"SIN_RIESGO",respuesta.id(),null);
            if (!posponer) return guardar(registro.id,"ALERTA",respuesta.id(),null);
            var dto=new SesionAgendaRequestDto(sesion.getFecha(),sesion.getHoraInicio(),sesion.getHoraFin(),
                EstadoDisponibilidad.POSPUESTO,sesion.getRevision(),
                "Riesgo meteorologico, evaluacion "+respuesta.id()+". "+respuesta.motivo(),respuesta.id());
            coordinacion.reprogramar(sesion.getAgendaId(),sesion.getFechaOriginal().toString(),dto);
            return guardar(registro.id,"POSPUESTA",respuesta.id(),null);
        } catch (FeignException.Conflict ex) {
            return guardar(registro.id,"OBSOLETA",null,"El horario cambio durante la evaluacion");
        } catch (RuntimeException ex) {
            return guardar(registro.id,"ERROR",null,ex.getClass().getSimpleName());
        }
    }

    private EvaluacionAgenda obtenerRegistro(String clave,SesionAgenda sesion) {
        var existente=evaluaciones.findByClave(clave);
        if (existente.isPresent()) return existente.get();
        var registro=new EvaluacionAgenda();
        registro.clave=clave;registro.sesionId=sesion.getId();registro.revisionSesion=sesion.getRevision();
        registro.proximoIntento=ahora();
        try { return tx.execute(status -> evaluaciones.saveAndFlush(registro)); }
        catch (org.springframework.dao.DataIntegrityViolationException ex) {
            return evaluaciones.findByClave(clave).orElseThrow(() -> ex);
        }
    }

    private EvaluacionAgenda guardar(Long id,String estado,Long consulta,String error) {
        return tx.execute(status -> {
            var registro=evaluaciones.bloquear(id).orElseThrow();
            if ("POSPUESTA".equals(registro.estado)) return registro;
            registro.estado=estado;registro.consultaClimaId=consulta;registro.ultimoError=error;
            registro.intentos++;
            registro.proximoIntento=ahora().plusMinutes(Math.min(15,Math.max(1,registro.intentos)));
            return evaluaciones.saveAndFlush(registro);
        });
    }

    public void revisarProximas() {
        var hoy=ahora();
        for (var sesion : sesiones.proximas(hoy.toLocalDate(),hoy.plusHours(horizonte).toLocalDate(),org.springframework.data.domain.Pageable.unpaged())) {
            if (!sesion.getFecha().atTime(sesion.getHoraInicio()).isAfter(ahora())) continue;
            try { evaluar(sesion.getId(),false); }
            catch (RuntimeException ex) { org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo evaluar la sesion {} ({})",sesion.getId(),ex.getClass().getSimpleName()); }
        }
    }
    private LocalDateTime ahora() { return LocalDateTime.now(clock); }
}
