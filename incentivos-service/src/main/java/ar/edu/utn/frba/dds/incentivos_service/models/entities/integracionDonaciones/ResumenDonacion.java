package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "Resumenes_Donaciones")
public class ResumenDonacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "resumen_id")
    private Long id;

    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoDonacion estadoDonacion;

    @Column(name = "cantidad_bienes")
    private int cantidadBienes;

    @Column(name = "categoria_donada")
    private String categoriaDonada;

    @Column(name = "nombre_entidad_destino")
    private String nombreEntidadBeneficiariaDestinataria;

    protected ResumenDonacion() {}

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
                donacion.getCategoria() != null ? donacion.getCategoria() : donacion.getSubcategoria(),
                donacion.getEntidadBeneficiariaDestino()
        );
    }

    // Getters
    public String getCategoriaDonada() { return categoriaDonada; }
    public int getCantidadBienes() { return cantidadBienes; }
    public LocalDate getFecha() { return fecha; }
    public String getNombreEntidadBeneficiariaDestinataria() { return nombreEntidadBeneficiariaDestinataria; }
    public Long getId() { return id; }
}
