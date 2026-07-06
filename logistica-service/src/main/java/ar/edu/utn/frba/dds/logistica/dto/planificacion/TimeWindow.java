package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import com.fasterxml.jackson.annotation.JsonProperty;

public class TimeWindow {
  @JsonProperty("start_time")
  private String startTime;

  @JsonProperty("end_time")
  private String endTime;

  public TimeWindow(String startTime, String endTime) {
    this.startTime = startTime;
    this.endTime = endTime;
  }

  // Getters
  public String getStartTime() { return startTime; }
  public String getEndTime() { return endTime; }
}
