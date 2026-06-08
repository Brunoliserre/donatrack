package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;

import java.time.LocalDate;

public class ResumenDonacion {
    private LocalDate fecha;
    private EstadoDonacion estadoDonacion;
    private int cantidadBienes;
    private String categoriaDonada;
    private String nombreEntidadBeneficiariaDestinataria;

    public ResumenDonacion(LocalDate fecha, EstadoDonacion estadoDonacion, int cantidadBienes, String categoriaDonada, String nombreEntidadBeneficiariaDestinataria){
        this.fecha = fecha;
        this.estadoDonacion = estadoDonacion;
        this.cantidadBienes = cantidadBienes;
        this.categoriaDonada = categoriaDonada;
        this.nombreEntidadBeneficiariaDestinataria = nombreEntidadBeneficiariaDestinataria;
    }

    public boolean fueExitosa() {
        return this.estadoDonacion == EstadoDonacion.ENTREGADA;
    }

    public ResumenDonacion crearDesde(Donacion donacion){
        return new ResumenDonacion(
                donacion.getFechaDeAsignacion(),
                donacion.getEstadoActual(),
                donacion.getCantidad(),
                donacion.getSubcategoria().getNombre(),
                obtenerEntidadDestino(donacion)
        );
    }

    private String obtenerEntidadDestino(Donacion donacion){
        AsignacionDonacion asignacion = donacion.getAsignacion();
        if (asignacion == null) return null;

        Necesidad necesidad = asignacion.getNecesidad();
        if (necesidad == null) return null;

        // si Necesidad tiene getEntidadBeneficiaria()
        return necesidad.getEntidadBeneficiaria().getRazonSocial();
    }

    // Getters
    public String getCategoriaDonada() { return categoriaDonada; }
    public int getCantidadBienes() { return cantidadBienes; }
    public LocalDate getFecha() { return fecha; }
    public String getNombreEntidadBeneficiariaDestinataria() { return nombreEntidadBeneficiariaDestinataria; }
}
