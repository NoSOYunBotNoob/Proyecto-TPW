
package com.eventoitch.notificaciones.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.eventoitch.notificaciones.model.Notificacion;

@Service
public class CorreoService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    public CorreoService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void enviarCorreo(Notificacion notificacion, String destinatario) {

        if (remitente == null || remitente.isBlank()) {
            throw new IllegalStateException(
                    "No se ha configurado el correo remitente SMTP");
        }

        SimpleMailMessage correo = new SimpleMailMessage();

        correo.setFrom(remitente);
        correo.setTo(destinatario);
        correo.setSubject(notificacion.getTitulo());
        correo.setText(notificacion.getMensaje());

        mailSender.send(correo);
    }
}
