package com.eventoitch.notificaciones.service;

import com.eventoitch.notificaciones.dto.EntregaRequest;
import com.eventoitch.notificaciones.model.Notificacion;
import com.eventoitch.notificaciones.repository.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EntregaNotificacionService {
    private final NotificacionRepository repository;
    private final TipoNotificacionRepository tipos;
    private final TransactionTemplate tx;
    public EntregaNotificacionService(NotificacionRepository repository,TipoNotificacionRepository tipos,
            PlatformTransactionManager manager) {
        this.repository=repository;this.tipos=tipos;
        this.tx=new TransactionTemplate(manager);
    }
    public Notificacion entregar(EntregaRequest solicitud) {
        String huella=huella(solicitud.toString());
        var existente=repository.findByClaveIdempotencia(solicitud.clave());
        if (existente.isPresent()) return verificar(existente.get(),huella);
        var tipo=tipos.findByNombre(solicitud.tipoCodigo())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Tipo de notificacion desconocido"));
        var notificacion=new Notificacion();
        notificacion.setUsuarioId(solicitud.usuarioId());
        notificacion.setTitulo(solicitud.titulo());
        notificacion.setMensaje(solicitud.mensaje());
        notificacion.setTipoNotificacion(tipo);
        notificacion.claveIdempotencia=solicitud.clave();
        notificacion.huellaSolicitud=huella;
        notificacion.eventoId=solicitud.eventoId();
        notificacion.agendaId=solicitud.agendaId();
        notificacion.sesionId=solicitud.sesionId();
        if (solicitud.correo()) {
            // Resolver el correo pertenece al publicador; el aviso de la aplicacion se conserva aun si Usuarios falla.
            notificacion.correoEstado="PENDIENTE";
            notificacion.correoProximoIntento=ahora();
        }
        try {
            return tx.execute(status -> repository.saveAndFlush(notificacion));
        } catch (DataIntegrityViolationException conflicto) {
            return repository.findByClaveIdempotencia(solicitud.clave())
                .map(n -> verificar(n,huella)).orElseThrow(() -> conflicto);
        }
    }

    public Notificacion solicitarCorreo(Long id,String destinatario,boolean reintentar) {
        return tx.execute(status -> {
            var n=repository.bloquear(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Notificacion inexistente"));
            if (n.eliminado) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Notificacion eliminada");
            if (destinatario!=null && n.correoDestinatario!=null && !destinatario.equalsIgnoreCase(n.correoDestinatario))
                throw new ResponseStatusException(HttpStatus.CONFLICT,"La notificacion ya tiene otro destinatario de correo");
            if ("ENVIADO".equals(n.correoEstado) || "ENVIANDO".equals(n.correoEstado)) return n;
            if ("INCIERTO".equals(n.correoEstado) && !reintentar)
                throw new ResponseStatusException(HttpStatus.CONFLICT,"La entrega anterior es incierta; revise antes de solicitar reintento");
            if (destinatario!=null) n.correoDestinatario=destinatario;
            n.correoEstado="PENDIENTE";
            n.correoProximoIntento=ahora();
            n.correoActualizado=ahora();
            return repository.saveAndFlush(n);
        });
    }

    private Notificacion verificar(Notificacion n,String huella) {
        if (!Objects.equals(n.huellaSolicitud,huella))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La clave corresponde a otra notificacion");
        return n;
    }
    private String huella(String texto) {
        try { return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
}
