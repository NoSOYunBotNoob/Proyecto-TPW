package com.eventoitch.notificaciones;
import com.eventoitch.entity.Inscripcion;
import java.time.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class AvisosInscripciones {
    private final AvisoInscripcionRepository repository;
    private final boolean correo;
    public AvisosInscripciones(AvisoInscripcionRepository repository, @Value("${app.notificaciones.correo:false}") boolean correo) {
        this.repository = repository;
        this.correo = correo;
    }
    public void registrar(Inscripcion inscripcion, String titulo, String detalle) {
        AvisoInscripcion aviso = new AvisoInscripcion();
        aviso.clave="inscripcion-"+inscripcion.getId()+"-"+UUID.randomUUID();
        aviso.usuarioId = inscripcion.getEstudianteId();
        aviso.eventoId = inscripcion.getEventoId();
        aviso.agendaId = inscripcion.getAgendaId();
        aviso.titulo = titulo;
        aviso.mensaje="Evento "+inscripcion.getEventoId()+", inscripcion "+inscripcion.getId()+". "+detalle;
        aviso.correo = correo;
        aviso.proximoIntento = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        repository.save(aviso);
    }

    public void registrarSolicitud(com.eventoitch.entity.SolicitudParticipacion solicitud, Long destinatario,
        String titulo, String detalle) {
        AvisoInscripcion aviso = new AvisoInscripcion();
        aviso.clave = "participacion-" + solicitud.getId() + "-" + solicitud.getEstado();
        aviso.usuarioId = destinatario;
        aviso.eventoId = solicitud.getEventoId();
        aviso.agendaId = solicitud.getAgendaId();
        aviso.titulo = titulo;
        aviso.mensaje = "Solicitud " + solicitud.getId() + ", evento " + solicitud.getEventoId() + ". " + detalle;
        aviso.correo = correo;
        aviso.proximoIntento = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        repository.save(aviso);
    }
}
