package ar.utn.donatrack.domain.entidades;

public class Periodo {
    private String nombre;
    private Integer duracionEnDias;

    public Periodo(String nombre, Integer duracionEnDias) {
        this.nombre = nombre;
        this.duracionEnDias = duracionEnDias;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getDuracionEnDias() {
        return duracionEnDias;
    }
}