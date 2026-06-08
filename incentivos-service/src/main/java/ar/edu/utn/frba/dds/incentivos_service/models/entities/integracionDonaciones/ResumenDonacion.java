package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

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

    public static ResumenDonacion crearDesde(DonacionExternaDTO donacion){
        return new ResumenDonacion(
                donacion.getFechaDeAsignacion(),
                donacion.getEstado(),
                donacion.getCantidad(),
                donacion.getSubcategoria(),
                donacion.getEntidadBeneficiariaDestino()
        );
    }

    // Getters
    public String getCategoriaDonada() { return categoriaDonada; }
    public int getCantidadBienes() { return cantidadBienes; }
    public LocalDate getFecha() { return fecha; }
    public String getNombreEntidadBeneficiariaDestinataria() { return nombreEntidadBeneficiariaDestinataria; }
}
