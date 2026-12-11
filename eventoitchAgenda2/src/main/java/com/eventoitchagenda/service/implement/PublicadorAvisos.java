package com.eventoitchagenda.service.implement;

import com.eventoitchagenda.client.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@ConditionalOnProperty(name="app.notificaciones.automatico", havingValue="true", matchIfMissing = true)
public class PublicadorAvisos {
    private final AvisoAgendaRepository avisos;
    private final DestinatarioAvisoRepository destinatarios;
    private final AudienciaClient inscripciones;
    private final ContextoEventoClient eventos;
    private final NotificacionesClient notificaciones;
    private final TransactionTemplate tx;
    public PublicadorAvisos(AvisoAgendaRepository avisos, DestinatarioAvisoRepository destinatarios,
        AudienciaClient inscripciones, ContextoEventoClient eventos, NotificacionesClient notificaciones,
        PlatformTransactionManager manager) {
        this.avisos = avisos;
        this.destinatarios = destinatarios;
        this.inscripciones = inscripciones;
        this.eventos = eventos;
        this.notificaciones = notificaciones;
        this.tx = new TransactionTemplate(manager);
    }
    @Scheduled(fixedDelayString="${app.notificaciones.intervalo-ms:5000}", initialDelayString="${app.notificaciones.intervalo-ms:5000}")
    public void publicar() {
        for (Long id : avisos.pendientes(ahora(), PageRequest.of(0, 20))) {
            try { procesar(id); }
            catch (RuntimeException ex) { fallo(id, ex); }
        }
    }
    public void procesar(Long id) {
        var aviso = avisos.findById(id).orElseThrow();
        if (aviso.completado || aviso.proximoIntento.isAfter(ahora())) return;
        if (!aviso.audienciaResuelta) {
            var alumnos = inscripciones.listar(aviso.agendaId);
            var evento = eventos.historial(aviso.eventoId);
            if (alumnos == null || evento == null || !aviso.eventoId.equals(evento.id()) || evento.organizadorId() == null)
                throw new IllegalStateException("Audiencia incompleta");
            var usuarios = new TreeSet<Long>();
            usuarios.add(evento.organizadorId());
            for (var alumno : alumnos) {
                if (alumno == null || alumno.estudianteId() == null || alumno.estado() == null || alumno.eliminado() == null)
                    throw new IllegalStateException("Inscripcion incompleta");
                if (!alumno.eliminado() && Set.of("INSCRITO","EN_LISTA_ESPERA").contains(alumno.estado()))
                    usuarios.add(alumno.estudianteId());
            }
            tx.executeWithoutResult(status -> {
                var actual = avisos.bloquear(id).orElseThrow();
                if (actual.audienciaResuelta) return;
                for (Long usuario : usuarios) {
                    var destinatario = new DestinatarioAviso();
                    destinatario.avisoId = id;
                    destinatario.usuarioId = usuario;
                    destinatarios.save(destinatario);
                }
                actual.audienciaResuelta = true;
            });
        }
        for (var destinatario : destinatarios.findByAvisoIdAndEntregadoFalseOrderById(id, PageRequest.of(0, 25))) {
            String clave = aviso.clave+"-usuario-"+destinatario.usuarioId;
            var solicitud = new NotificacionesClient.Solicitud(clave, destinatario.usuarioId, aviso.titulo, aviso.mensaje,
                aviso.tipoCodigo, aviso.eventoId, aviso.agendaId, aviso.sesionId, aviso.correo);
            var respuesta = notificaciones.entregar(solicitud);
            if (respuesta == null || respuesta.id() == null || !clave.equals(respuesta.claveIdempotencia()))
                throw new IllegalStateException("Respuesta de Notificaciones incompatible");
            tx.executeWithoutResult(status -> {
                var actual = destinatarios.findById(destinatario.id).orElseThrow();
                actual.entregado = true;
                actual.notificacionId = respuesta.id();
                destinatarios.save(actual);
            });
        }
        tx.executeWithoutResult(status -> {
            var actual = avisos.bloquear(id).orElseThrow();
            actual.completado = !destinatarios.existsByAvisoIdAndEntregadoFalse(id);
            actual.ultimoError = null;
            actual.proximoIntento = ahora().plusSeconds(1);
        });
    }
    private void fallo(Long id, RuntimeException ex) {
        tx.executeWithoutResult(status -> {
            var aviso = avisos.bloquear(id).orElseThrow();
            aviso.intentos++;
            aviso.ultimoError = ex.getClass().getSimpleName();
            aviso.proximoIntento = ahora().plusSeconds(Math.min(3600L, 5L*(1L<<Math.min(9, aviso.intentos))));
        });
    }
    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
}
