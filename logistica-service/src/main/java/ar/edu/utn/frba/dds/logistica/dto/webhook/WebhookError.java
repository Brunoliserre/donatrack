package ar.edu.utn.frba.dds.logistica.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookError {

  private String code;
  private String message;

  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }

  public String getMessage() { return message; }
  public void setMessage(String message) { this.message = message; }
}