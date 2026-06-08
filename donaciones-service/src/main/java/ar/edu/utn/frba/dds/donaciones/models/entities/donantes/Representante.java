package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import java.util.ArrayList;
import java.util.List;

public class Representante {
    private String nombre;
    private List<MedioContacto> mediosContacto = new ArrayList<>();

    public Representante() {}

    public Representante(String nombre) {
        this.nombre = nombre;
    }

    public void agregarMedioContacto(MedioContacto medioContacto) {
        this.mediosContacto.add(medioContacto);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public List<MedioContacto> getMediosContacto() { return mediosContacto; }
    public void setMediosContacto(List<MedioContacto> mediosContacto) { this.mediosContacto = mediosContacto; }
}
