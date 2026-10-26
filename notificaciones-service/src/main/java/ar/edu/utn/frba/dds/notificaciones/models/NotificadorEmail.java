package ar.edu.utn.frba.dds.notificaciones.models;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class NotificadorEmail implements MedioNotificacion {

    private final JavaMailSender mailSender;

    @Value("${mail.from:noreply@donatrack.com}")
    private String from;

    public NotificadorEmail(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void enviar(String destinatario, String mensaje) {
        enviar(destinatario, "DonaTrack - Notificación", mensaje);
    }

    @Override
    public void enviar(String destinatario, String asunto, String mensaje) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(destinatario);
        mail.setSubject(asunto);
        mail.setText(mensaje);
        mailSender.send(mail);
    }
}
