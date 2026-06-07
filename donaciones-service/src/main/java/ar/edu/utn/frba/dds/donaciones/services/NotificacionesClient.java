package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class NotificacionesClient {

    private final RestTemplate restTemplate;
    private final String notificacionesUrl;

    public NotificacionesClient(@Value("${notificaciones.service.url:http://localhost:8081}") String notificacionesUrl) {
        this.restTemplate = new RestTemplate();
        this.notificacionesUrl = notificacionesUrl;
    }

    public void notificarEntregaConfirmada(Donacion donacion) {
        enviar(Map.of(
                "tipo", "ENTREGA_CONFIRMADA",
                "donacionId", donacion.getId().toString(),
                "mensaje", "Tu donacion fue entregada exitosamente."
        ));
    }

    public void notificarAsignacionAEntidad(Necesidad necesidad) {
        String entidad = necesidad.getEntidadBeneficiaria() != null
                ? necesidad.getEntidadBeneficiaria().getRazonSocial()
                : "Entidad";
        enviar(Map.of(
                "tipo", "DONACION_ASIGNADA_ENTIDAD",
                "destinatario", entidad,
                "mensaje", "Se asignó una donación a tu necesidad: " + necesidad.getDescripcion()
        ));
    }

    public void notificarAsignacionADonante(Donacion donacion) {
        String contacto = donacion.getDonante().obtenerMedioPredeterminado() != null
                ? donacion.getDonante().obtenerMedioPredeterminado().getDetalle()
                : "sin-contacto";
        enviar(Map.of(
                "tipo", "DONACION_ASIGNADA_DONANTE",
                "destinatario", contacto,
                "mensaje", "Tu donacion fue asignada a una entidad beneficiaria."
        ));
    }

    public void notificarInactividad(Donante donante) {
        String contacto = donante.obtenerMedioPredeterminado() != null
                ? donante.obtenerMedioPredeterminado().getDetalle()
                : "sin-contacto";
        enviar(Map.of(
                "tipo", "DONANTE_INACTIVO",
                "destinatario", contacto,
                "mensaje", "Hola " + donante.getNombreRazonSocial() + ", hace más de 20 días que no registrás actividad. ¡Te esperamos!"
        ));
    }

    private void enviar(Map<String, String> payload) {
        try {
            restTemplate.postForEntity(notificacionesUrl + "/notificaciones", payload, Void.class);
        } catch (RestClientException e) {
            System.err.println("[NotificacionesClient] Error al enviar notificacion: " + e.getMessage());
        }
    }
}
