package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;

import java.time.LocalDate;

public class Administrador {
    private Long id;
    private String nombreUsuario;

    public Administrador() {}

    public Administrador(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public void registrarDonante(Donante donante) {
    }

    public Boolean registrarCargaDonacion(CargaDonacion carga) {
        return true;
    }

    public Boolean importarDonantes(String rutaArchivo) {
        return true;
    }

    public void marcarDonacionVencida(Donacion donacion, String justificacion) {
        donacion.marcarVencida(justificacion);
    }

    public AsignacionDonacion confirmarAsignacion(Donacion donacion, Necesidad necesidad, Double score) {
        AsignacionDonacion asignacion = new AsignacionDonacion(donacion, necesidad, score, LocalDate.now());
        donacion.marcarAsignacionRealizada(asignacion);
        return asignacion;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
}
