package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

public class Periodo {
    private String nombre;
    private int duracionEnDias;

    public Periodo(String nombre, int duracionEnDias) {
        this.nombre = nombre;
        this.duracionEnDias = duracionEnDias;
    }

    public String getNombre() {
        return nombre;
    }

    public int getDuracionEnDias() {
        return duracionEnDias;
    }
}