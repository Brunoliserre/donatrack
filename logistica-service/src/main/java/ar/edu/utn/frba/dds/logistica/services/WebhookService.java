package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.config.CredencialesPlanificador;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookPayload;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class WebhookService {

  private final CredencialesPlanificador credenciales;

  private final ObjectMapper objectMapper = new ObjectMapper();

  public WebhookService(CredencialesPlanificador credenciales) {
    this.credenciales = credenciales;
  }

  /* Verifica la firma HMAC SHA-256 del webhook.
     Usa comparación en tiempo constante para prevenir timing attacks.
  */
  public boolean verificarFirma(String rawBody, String signatureHeader) {
    try {
      // El header viene como "sha256=<hash>"
      String firmaRecibida = signatureHeader.replace("sha256=","");

      // Crear instancia de Mac con el agoritmo HMAC-SHA256
      Mac mac = Mac.getInstance("HmacSHA256");

      // Configurar la clave secreta
      SecretKeySpec secretKey = new SecretKeySpec(credenciales.getClientSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");

      // Inicializar el Mac con esa clave
      mac.init(secretKey);

      // Calcular el hash del body del webhook
      byte[] hash = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));

      // Convetir a hex
      StringBuilder firmaEsperada = new StringBuilder();
      for (byte b : hash) {
        firmaEsperada.append(String.format("%02x", b));
      }

      // Comparación en tiempo constante (previene timing attacks)
      return MessageDigest.isEqual(
          firmaEsperada.toString().getBytes(),
          firmaRecibida.getBytes()
      );

      } catch (Exception e) {
        return false;
    }
  }

  // Parsea el body crudo del webhook al DTO correspondiente
  public WebhookPayload parsearPayload(String rawBody) {
    try {
      return objectMapper.readValue(rawBody, WebhookPayload.class);
    } catch (Exception e) {
      throw new RuntimeException("Error al parsear el webhook payload", e);
    }
  }
}
