package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

public class Humano extends Donante {
    private int edad;
    private String direccion;
    private String genero;

    public Humano(String nombreRazonSocial, int documento, TipoDocumento tipoDocumento,
                int edad, String direccion, String genero) {
        super(nombreRazonSocial, documento, tipoDocumento);
        this.edad = edad;
        this.direccion = direccion;
        this.genero = genero;
    }

    public int getEdad() {
        return edad;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getGenero() {
        return genero;
    }
}