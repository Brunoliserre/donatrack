package donantes;

public class Humano extends Donante {
    private Integer edad;
    private String direccion;
    private String genero;

    public Humano(String nombreRazonSocial, Integer documento, TipoDocumento tipoDocumento,
                Integer edad, String direccion, String genero) {
        super(nombreRazonSocial, documento, tipoDocumento);
        this.edad = edad;
        this.direccion = direccion;
        this.genero = genero;
    }

    public Integer getEdad() {
        return edad;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getGenero() {
        return genero;
    }
}