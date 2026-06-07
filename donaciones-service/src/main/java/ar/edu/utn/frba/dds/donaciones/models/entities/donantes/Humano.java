package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import java.time.LocalDate;
import java.time.MonthDay;

public class Humano extends Donante {
    private LocalDate fechaNacimiento;
    private String direccion;
    private String genero;

    public Humano() {}

    public Humano(String nombreRazonSocial, long documento, TipoDocumento tipoDocumento,
                LocalDate fechaNacimiento, String direccion, String genero) {
        super(nombreRazonSocial, documento, tipoDocumento);
        this.fechaNacimiento = fechaNacimiento;
        this.direccion = direccion;
        this.genero = genero;
    }

    public int getEdad() {
        if (fechaNacimiento == null) return 0;
        LocalDate hoy = LocalDate.now();
        int edad = hoy.getYear() - fechaNacimiento.getYear();
        if (MonthDay.now().isBefore(MonthDay.from(fechaNacimiento))) {
            edad--;
        }
        return edad;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getGenero() {
        return genero;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public void setGenero(String genero) { this.genero = genero; }
}