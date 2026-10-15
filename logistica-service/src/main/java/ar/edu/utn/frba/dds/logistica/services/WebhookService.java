package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.config.CredencialesPlanificador;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookPayload;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class WebhookService {

  private final CredencialesPlanificador credenciales;

  private final ObjectMapper objectMapper = new ObjectMapper();

  public WebhookService(CredencialesPlanificador credenciales) {
    this.credenciales = credenciales;
  }

  private static final String PREFIJO_FIRMA = "sha256=";

  /* Verifica la firma HMAC SHA-256 del webhook (header "X-Signature: sha256=<hex>"),
     calculada con el clientSecret sobre el body crudo.
     Usa comparación en tiempo constante para prevenir timing attacks.
  */
  public boolean verificarFirma(byte[] rawBody, String signatureHeader) {
    if (signatureHeader == null || !signatureHeader.startsWith(PREFIJO_FIRMA)) {
      return false;
    }
    String firmaRecibida = signatureHeader.substring(PREFIJO_FIRMA.length()).toLowerCase();

    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(
          credenciales.getClientSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      String firmaEsperada = HexFormat.of().formatHex(mac.doFinal(rawBody));

      return MessageDigest.isEqual(
          firmaEsperada.getBytes(StandardCharsets.UTF_8),
          firmaRecibida.getBytes(StandardCharsets.UTF_8)
      );
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("No se pudo calcular la firma HMAC del webhook", e);
    }
  }

  // Parsea el body crudo del webhook al DTO correspondiente
  public WebhookPayload parsearPayload(byte[] rawBody) {
    try {
      return objectMapper.readValue(rawBody, WebhookPayload.class);
    } catch (IOException e) {
      throw new IllegalArgumentException("Payload de webhook inválido: " + e.getMessage(), e);
    }
  }
}
