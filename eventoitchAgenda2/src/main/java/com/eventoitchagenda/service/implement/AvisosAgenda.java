package com.eventoitchagenda.service.implement;

import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.AvisoAgendaRepository;
import com.eventoitchagenda.repository.DestinatarioAvisoRepository;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvisosAgenda {
    private final AvisoAgendaRepository repository;
    private final DestinatarioAvisoRepository destinatarios;
    private final boolean correo;
    public AvisosAgenda(AvisoAgendaRepository repository, DestinatarioAvisoRepository destinatarios,
    @Value("${app.notificaciones.correo:false}") boolean correo) {
        this.repository = repository;
        this.destinatarios = destinatarios;
        this.correo = correo;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarRiesgo(SesionAgenda sesion, Long organizadorId, String tituloEvento,
        Long revisionUbicacion, String motivo) {
        String clave="clima-sesion-"+sesion.getId()+"-revision-"+sesion.getRevision()+"-ubicacion-"+revisionUbicacion;
        if (repository.existsByClave(clave)) return;
        AvisoAgenda aviso = new AvisoAgenda();
        aviso.clave = clave;
        aviso.agendaId = sesion.getAgendaId();
        aviso.eventoId = sesion.getEventoId();
        aviso.sesionId = sesion.getId();
        aviso.titulo="Evento en riesgo por condiciones meteorológicas";
        String nombre = tituloEvento == null || tituloEvento.isBlank() ? "Evento "+sesion.getEventoId() : tituloEvento;
        aviso.mensaje = nombre+". Sesión del "+sesion.getFecha()+" de "+sesion.getHoraInicio()+" a "+sesion.getHoraFin()
            +". "+(motivo == null || motivo.isBlank() ? "El pronóstico indica riesgo." : motivo.strip()+".")
            +" La programación se mantiene sin cambios. Decide si mantienes el evento, cambias la sede, reprogramas o cancelas.";
        aviso.tipoCodigo="CLIMA";
        aviso.correo = false;
        // El riesgo avisa al responsable; las decisiones conservan la audiencia de participantes existente.
        aviso.audienciaResuelta = true;
        aviso.proximoIntento = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        // save puede devolver otra instancia administrada por la version inicial no nula.
        AvisoAgenda guardado = repository.saveAndFlush(aviso);
        DestinatarioAviso destinatario = new DestinatarioAviso();
        destinatario.avisoId = guardado.id;
        destinatario.usuarioId = organizadorId;
        destinatarios.save(destinatario);
    }
    public void registrar(SesionAgenda sesion, String anterior, String motivo) {
        registrar(sesion, anterior, motivo, null);
    }

    public void registrarTraslado(SesionAgenda sesion, String anterior, String motivo) {
        registrar(sesion, anterior, motivo,"Cambio de sede");
    }

    private void registrar(SesionAgenda sesion, String anterior, String motivo, String titulo) {
        String clave="agenda-sesion-"+sesion.getId()+"-revision-"+sesion.getRevision();
        if (repository.existsByClave(clave)) return;
        AvisoAgenda aviso = new AvisoAgenda();
        aviso.clave = clave;
        aviso.agendaId = sesion.getAgendaId();
        aviso.eventoId = sesion.getEventoId();
        aviso.sesionId = sesion.getId();
        aviso.titulo = titulo != null ? titulo : switch (sesion.getEstadoDisponibilidad()) {
            case POSPUESTO -> "Sesion pospuesta";
            case CANCELADO -> "Sesion cancelada definitivamente";
            case BLOQUEADO -> "Sesion bloqueada";
            case RESERVADO -> "Horario de sesion actualizado";
        };
        if (sesion.isEliminado()) aviso.titulo="Sesion retirada de la programacion";
        aviso.tipoCodigo = sesion.getConsultaClimaId() == null ? "EVENTO" : "CLIMA";
        aviso.mensaje="Evento "+sesion.getEventoId()+", agenda "+sesion.getAgendaId()+", sesion "+sesion.getId()
            +". Programacion anterior "+anterior+". Programacion actual "+describir(sesion)+"."
            +(motivo == null || motivo.isBlank() ? "" : " Motivo "+motivo.strip()+".");
        aviso.correo = correo;
        aviso.proximoIntento = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        repository.save(aviso);
    }
    public static String describir(SesionAgenda sesion) {
        return "espacio "+sesion.getEspacioId()+", "+sesion.getFecha()+" de "+sesion.getHoraInicio()+" a "+sesion.getHoraFin()+" ("+sesion.getEstadoDisponibilidad()+")"+(sesion.isEliminado() ? " retirada de la programacion" : "");
    }
}
