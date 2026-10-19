package ar.edu.utn.frba.dds.logistica.dto.planificacion;

/**
 * Ventana horaria de la jornada, en formato ISO 8601 UTC (ej. 2026-03-18T08:00:00.000Z).
 */
public class TimeWindow {

  private String start;
  private String end;

  public TimeWindow(String start, String end) {
    this.start = start;
    this.end = end;
  }

  // Getters
  public String getStart() { return start; }
  public String getEnd() { return end; }
}
