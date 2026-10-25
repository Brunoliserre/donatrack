package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Representante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificacionesClient {

    private final RestTemplate restTemplate;
    private final String notificacionesUrl;

    public NotificacionesClient(@Value("${notificaciones.service.url:http://localhost:8081}") String notificacionesUrl,
                                ServiceTokenInterceptor token) {
        this.restTemplate = new RestTemplate();
        this.restTemplate.getInterceptors().add(token);
        this.notificacionesUrl = notificacionesUrl;
    }

    public void notificarEntregaConfirmada(Donacion donacion) {
        if (donacion.getDonante() == null) return;
        MedioContacto medio = donacion.getDonante().obtenerMedioPredeterminado();
        if (medio == null) return;

        enviar(Map.of(
                "tipo",         "ENTREGA_CONFIRMADA",
                "destinatario", medio.getDetalle(),
                "tipoMedio",    medio.getTipo().name(),
                "mensaje",      "Tu donación fue entregada exitosamente."
        ), clave("DONANTE", donacion.getDonante().getId()));
    }

    public void notificarAsignacionAEntidad(Necesidad necesidad) {
        EntidadBeneficiaria entidad = necesidad.getEntidadBeneficiaria();
        if (entidad == null) return;

        List<Representante> representantes = entidad.getRepresentantes();
        if (representantes.isEmpty()) return;

        List<MedioContacto> medios = representantes.get(0).getMediosContacto();
        if (medios.isEmpty()) return;

        MedioContacto medio = medios.get(0);
        enviar(Map.of(
                "tipo",        "DONACION_ASIGNADA_ENTIDAD",
                "destinatario", medio.getDetalle(),
                "tipoMedio",   medio.getTipo().name(),
                "mensaje",     "Se asignó una donación a tu necesidad: " + necesidad.getDescripcion()
        ), clave("ENTIDAD", entidad.getId()));
    }

    public void notificarAsignacionADonante(Donante donante) {
        MedioContacto medio = donante.obtenerMedioPredeterminado();
        if (medio == null) return;

        enviar(Map.of(
                "tipo",        "DONACION_ASIGNADA_DONANTE",
                "destinatario", medio.getDetalle(),
                "tipoMedio",   medio.getTipo().name(),
                "mensaje",     "Tu donación fue asignada a una entidad beneficiaria."
        ), clave("DONANTE", donante.getId()));
    }

    public void notificarInactividad(Donante donante) {
        MedioContacto medio = donante.obtenerMedioPredeterminado();
        if (medio == null) return;

        enviar(Map.of(
                "tipo",        "DONANTE_INACTIVO",
                "destinatario", medio.getDetalle(),
                "tipoMedio",   medio.getTipo().name(),
                "mensaje",     "Hola " + donante.getNombreRazonSocial() + ", hace más de 20 días que no registrás actividad en DonaTrack. ¡Te esperamos!"
        ), clave("DONANTE", donante.getId()));
    }

    /**
     * Correo de bienvenida al donante que la administración registró en el depósito (sin cuenta en la plataforma),
     * para que acceda por primera vez. Va siempre por correo, no por el medio predeterminado: así lo pide el enunciado.
     *
     * ESQUELETO: todavía no se crea la cuenta de acceso ni el link de primer ingreso. Cuando estén (cuenta en el
     * auth-service + link para elegir la contraseña), agregar el link a {@code mensaje}. El envío real del correo depende
     * del notificador de email de notificaciones-service.
     */
    public void enviarBienvenida(Donante donante) {
        MedioContacto email = donante.getMediosContactos() == null ? null : donante.getMediosContactos().stream()
                .filter(m -> m.getTipo() != null && "EMAIL".equals(m.getTipo().name()))
                .findFirst().orElse(null);
        if (email == null) return;

        String linkPrimerIngreso = null;   // TODO: link de primer ingreso (cuenta del auth-service)
        enviar(Map.of(
                "tipo",        "BIENVENIDA_DONANTE",
                "destinatario", email.getDetalle(),
                "tipoMedio",   "EMAIL",
                "mensaje",     "¡Hola " + donante.getNombreRazonSocial() + "! Te registramos en DonaTrack."
                        + (linkPrimerIngreso == null
                            ? " Pronto vas a recibir el acceso a tu cuenta para seguir tus donaciones."
                            : " Ingresá por primera vez desde: " + linkPrimerIngreso)
        ));
    }

    private static String clave(String rol, Long id) {
        return id == null ? null : rol + ":" + id;
    }

    private void enviar(Map<String, String> payload) {
        enviar(payload, null);
    }

    private void enviar(Map<String, String> payload, String usuarioId) {
        Map<String, String> body = new HashMap<>(payload);
        if (usuarioId != null) body.put("usuarioId", usuarioId);
        try {
            restTemplate.postForEntity(notificacionesUrl + "/notificaciones", body, Void.class);
        } catch (RestClientException e) {
            System.err.println("[NotificacionesClient] Error al enviar notificacion: " + e.getMessage());
        }
    }
}
