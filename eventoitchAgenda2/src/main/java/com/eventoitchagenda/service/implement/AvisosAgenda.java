package com.eventoitchagenda.service.implement;

import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.repository.AvisoAgendaRepository;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AvisosAgenda {
    private final AvisoAgendaRepository repository;
    private final boolean correo;
    public AvisosAgenda(AvisoAgendaRepository repository,@Value("${app.notificaciones.correo:false}") boolean correo) {
        this.repository=repository;this.correo=correo;
    }
    public void registrar(SesionAgenda sesion,String anterior,String motivo) {
        registrar(sesion,anterior,motivo,null);
    }

    public void registrarTraslado(SesionAgenda sesion,String anterior,String motivo) {
        registrar(sesion,anterior,motivo,"Cambio de sede");
    }

    private void registrar(SesionAgenda sesion,String anterior,String motivo,String titulo) {
        String clave="agenda-sesion-"+sesion.getId()+"-revision-"+sesion.getRevision();
        if (repository.existsByClave(clave)) return;
        var aviso=new AvisoAgenda();
        aviso.clave=clave;
        aviso.agendaId=sesion.getAgendaId();
        aviso.eventoId=sesion.getEventoId();
        aviso.sesionId=sesion.getId();
        aviso.titulo=titulo!=null ? titulo : switch (sesion.getEstadoDisponibilidad()) {
            case POSPUESTO -> "Sesion pospuesta";
            case CANCELADO -> "Sesion cancelada definitivamente";
            case BLOQUEADO -> "Sesion bloqueada";
            case RESERVADO -> "Horario de sesion actualizado";
        };
        if (sesion.isEliminado()) aviso.titulo="Sesion retirada de la programacion";
        aviso.tipoCodigo=sesion.getConsultaClimaId()==null ? "EVENTO" : "CLIMA";
        aviso.mensaje="Evento "+sesion.getEventoId()+", agenda "+sesion.getAgendaId()+", sesion "+sesion.getId()
            +". Programacion anterior "+anterior+". Programacion actual "+describir(sesion)+"."
            +(motivo==null || motivo.isBlank() ? "" : " Motivo "+motivo.strip()+".");
        aviso.correo=correo;
        aviso.proximoIntento=LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        repository.save(aviso);
    }
    public static String describir(SesionAgenda sesion) {
        return "espacio "+sesion.getEspacioId()+", "+sesion.getFecha()+" de "+sesion.getHoraInicio()+" a "+sesion.getHoraFin()+" ("+sesion.getEstadoDisponibilidad()+")"+(sesion.isEliminado() ? " retirada de la programacion" : "");
    }
}
