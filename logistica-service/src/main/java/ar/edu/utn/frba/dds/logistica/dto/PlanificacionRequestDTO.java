package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PlanificacionRequestDTO {

    private LocalDate fechaOperativa;
    private List<DonacionLogisticaDTO> donaciones = new ArrayList<>();
    private List<Long> camionesIds = new ArrayList<>();

    public LocalDate getFechaOperativa() {
        return fechaOperativa;
    }

    public void setFechaOperativa(LocalDate fechaOperativa) {
        this.fechaOperativa = fechaOperativa;
    }

    public List<DonacionLogisticaDTO> getDonaciones() {
        return donaciones;
    }

    public void setDonaciones(List<DonacionLogisticaDTO> donaciones) {
        this.donaciones = donaciones;
    }

    public List<Long> getCamionesIds() {
        return camionesIds;
    }

    public void setCamionesIds(List<Long> camionesIds) {
        this.camionesIds = camionesIds;
    }
}
