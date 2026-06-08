package ar.edu.utn.frba.dds.notificaciones.models;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class NotificadorWhatsApp implements MedioNotificacion {

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @Value("${twilio.whatsapp-number}")
    private String from;

    @Override
    public void enviar(String destinatario, String mensaje) {
        Twilio.init(accountSid, authToken);
        Message.creator(
            new PhoneNumber("whatsapp:" + destinatario),
            new PhoneNumber("whatsapp:" + from),
            mensaje
        ).create();
    }
}
