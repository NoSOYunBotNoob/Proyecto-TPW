package com.eventoitch.notificaciones.service;

import com.eventoitch.notificaciones.repository.NotificacionRepository;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@ConditionalOnProperty(name="app.correo.automatico",havingValue="true",matchIfMissing=true)
public class PublicadorCorreo {
    private final NotificacionRepository repository;
    private final UsuarioCorreo usuarios;
    private final CorreoService correo;
    private final TransactionTemplate tx;
    private final boolean configurado;
    public PublicadorCorreo(NotificacionRepository repository,UsuarioCorreo usuarios,CorreoService correo,
            PlatformTransactionManager manager,@Value("${spring.mail.host:}") String host,
            @Value("${spring.mail.username:}") String remitente) {
        this.repository=repository;this.usuarios=usuarios;this.correo=correo;
        this.tx=new TransactionTemplate(manager);
        this.configurado=!host.isBlank() && !remitente.isBlank();
    }
    @Scheduled(fixedDelayString="${app.correo.intervalo-ms:30000}",initialDelayString="${app.correo.intervalo-ms:30000}")
    public void publicar() {
        tx.executeWithoutResult(status -> repository.marcarInciertos(ahora().minusMinutes(10)));
        for (Long id : repository.pendientes(ahora(),PageRequest.of(0,20))) procesar(id);
    }
    public void procesar(Long id) {
        var envio=tx.execute(status -> {
            var n=repository.bloquear(id).orElseThrow();
            if (!"PENDIENTE".equals(n.correoEstado) || n.correoProximoIntento.isAfter(ahora())) return null;
            n.correoIntentos++;
            n.correoActualizado=ahora();
            if (!configurado) {
                n.correoError="SMTP pendiente de configurar";
                n.correoProximoIntento=ahora().plusMinutes(15);
                return null;
            }
            n.correoEstado="ENVIANDO";
            return repository.saveAndFlush(n);
        });
        if (envio==null) return;
        String destinatario=envio.correoDestinatario;
        try {
            if (destinatario==null) destinatario=usuarios.obtener(envio.getUsuarioId());
        } catch (RuntimeException ex) {
            terminar(id,"PENDIENTE",null,"No fue posible resolver el correo del usuario");
            return;
        }
        try {
            correo.enviarCorreo(envio,destinatario);
            terminar(id,"ENVIADO",destinatario,null);
        } catch (RuntimeException ex) {
            // SMTP no garantiza si el servidor acepto un mensaje cuando se pierde la respuesta.
            terminar(id,"INCIERTO",destinatario,"El servidor SMTP no confirmo la entrega; requiere revision");
        }
    }
    private void terminar(Long id,String estado,String destinatario,String error) {
        tx.executeWithoutResult(status -> {
            var n=repository.bloquear(id).orElseThrow();
            n.correoEstado=estado;
            n.correoDestinatario=destinatario;
            n.correoError=error;
            n.correoActualizado=ahora();
            n.correoProximoIntento=ahora().plusMinutes(Math.min(60,Math.max(1,n.correoIntentos)*5));
            if ("ENVIADO".equals(estado)) n.correoEnviadoEn=ahora();
        });
    }
    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
}
