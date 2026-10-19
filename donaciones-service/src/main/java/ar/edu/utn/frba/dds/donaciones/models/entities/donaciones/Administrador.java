package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "Administradores")
public class Administrador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "administrador_id")
    private Long id;

    @Column(name = "nombre_usuario")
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
