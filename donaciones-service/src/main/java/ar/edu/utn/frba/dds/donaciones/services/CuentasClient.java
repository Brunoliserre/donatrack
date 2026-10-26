package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Cuentas del auth-service. Quien la administración registra en el depósito no tiene cuenta: el auth le crea una
 * (deshabilitada hasta el primer ingreso) y devuelve el link para elegir la contraseña, que va en el correo de bienvenida.
 */
@Service
public class CuentasClient {

    private final RestTemplate restTemplate;
    private final String authUrl;

    public CuentasClient(@Value("${auth.internal-url:http://localhost:8085}") String authUrl, ServiceTokenInterceptor token) {
        this.restTemplate = new RestTemplate();
        this.restTemplate.getInterceptors().add(token);
        this.authUrl = authUrl;
    }

    /**
     * El link de primer ingreso, o null si no se pudo crear: el auth no responde, o ese correo ya tiene una cuenta
     * (entonces la persona entra con la suya). El alta del donante no depende de esto.
     */
    public String invitar(Donante donante, String email) {
        if (donante.getId() == null || email == null) return null;
        try {
            Map<?, ?> respuesta = restTemplate.postForObject(authUrl + "/api/invitaciones", Map.of(
                    "email", email,
                    "nombre", donante.getNombreRazonSocial(),
                    "donanteId", donante.getId()), Map.class);
            return respuesta == null || respuesta.get("link") == null ? null : respuesta.get("link").toString();
        } catch (RestClientException e) {
            System.err.println("[CuentasClient] No se creó la cuenta del donante " + donante.getId() + ": " + e.getMessage());
            return null;
        }
    }
}
