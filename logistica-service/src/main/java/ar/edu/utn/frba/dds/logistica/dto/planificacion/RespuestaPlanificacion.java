package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Respuesta de POST /api/v1/plan-route: 202 si la solicitud fue aceptada,
 * 200 si ya existía una con el mismo requestId (se devuelve su estado actual).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RespuestaPlanificacion {

  private String requestId;
  private String status;

  public String getRequestId() { return requestId; }
  public void setRequestId(String requestId) { this.requestId = requestId; }

  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
}
