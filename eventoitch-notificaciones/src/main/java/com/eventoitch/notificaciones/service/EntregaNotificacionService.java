package com.eventoitch.notificaciones.service;

import com.eventoitch.notificaciones.dto.EntregaRequest;
import com.eventoitch.notificaciones.model.Notificacion;
import com.eventoitch.notificaciones.repository.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.eventoitch.notificaciones.model.TipoNotificacion;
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
    public EntregaNotificacionService(NotificacionRepository repository, TipoNotificacionRepository tipos,
        PlatformTransactionManager manager) {
        this.repository = repository;
        this.tipos = tipos;
        this.tx = new TransactionTemplate(manager);
    }
    public Notificacion entregar(EntregaRequest solicitud) {
        // correo es un dato heredado: no cambia el aviso ni permite encolar SMTP.
        String huella = huella(solicitud, false);
        String huellaAnteriorConCorreo = huella(solicitud, true);
        Optional<Notificacion> existente = repository.findByClaveIdempotencia(solicitud.clave());
        if (existente.isPresent()) return verificar(existente.get(), huella, huellaAnteriorConCorreo);
        TipoNotificacion tipo = tipos.findByNombre(solicitud.tipoCodigo())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Tipo de notificacion desconocido"));
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuarioId(solicitud.usuarioId());
        notificacion.setTitulo(solicitud.titulo());
        notificacion.setMensaje(solicitud.mensaje());
        notificacion.setTipoNotificacion(tipo);
        notificacion.claveIdempotencia = solicitud.clave();
        notificacion.huellaSolicitud = huella;
        notificacion.eventoId = solicitud.eventoId();
        notificacion.agendaId = solicitud.agendaId();
        notificacion.sesionId = solicitud.sesionId();
        try {
            return tx.execute(status -> repository.saveAndFlush(notificacion));
        } catch (DataIntegrityViolationException conflicto) {
            return repository.findByClaveIdempotencia(solicitud.clave())
                .map(n -> verificar(n, huella, huellaAnteriorConCorreo)).orElseThrow(() -> conflicto);
        }
    }

    public Notificacion solicitarCorreo(Long id, String destinatario, boolean reintentar) {
        // Ambas rutas historicas permanecen protegidas, pero no alteran filas ni colas.
        throw new ResponseStatusException(HttpStatus.GONE,
            "El correo electronico esta desactivado; solo se utilizan avisos dentro del sistema");
    }

    private Notificacion verificar(Notificacion n, String huella, String huellaAnteriorConCorreo) {
        if (!Objects.equals(n.huellaSolicitud, huella) && !Objects.equals(n.huellaSolicitud, huellaAnteriorConCorreo))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La clave corresponde a otra notificacion");
        return n;
    }
    private String huella(EntregaRequest solicitud, boolean correo) {
        EntregaRequest datos = new EntregaRequest(solicitud.clave(), solicitud.usuarioId(), solicitud.titulo(),
            solicitud.mensaje(), solicitud.tipoCodigo(), solicitud.eventoId(), solicitud.agendaId(),
            solicitud.sesionId(), correo);
        return huella(datos.toString());
    }
    private String huella(String texto) {
        try { return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
