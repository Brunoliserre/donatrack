package ar.edu.utn.frba.dds.donaciones.dto;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;

import java.util.ArrayList;
import java.util.List;

public class CargaDonacionRequest {

    private String descripcion;
    private List<BienRequestDTO> bienes = new ArrayList<>();

    public CargaDonacionRequest() {}

    public CargaDonacion aCargaDonacion() {
        List<Bien> bienesDominio = bienes.stream().map(BienRequestDTO::aBien).toList();
        return new CargaDonacion(descripcion, bienesDominio);
    }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public List<BienRequestDTO> getBienes() { return bienes; }
    public void setBienes(List<BienRequestDTO> bienes) { this.bienes = bienes; }
}
