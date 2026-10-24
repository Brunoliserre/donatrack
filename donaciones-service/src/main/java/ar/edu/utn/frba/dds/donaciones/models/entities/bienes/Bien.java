package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import java.time.LocalDate;

import jakarta.persistence.*;

@Entity
@Table(name = "Bienes")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo_bien")
public abstract class Bien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bien_id")
    private Long id;

    private String descripcion;
    private String foto;

    // TODO: El cascada siempre va a persistir la subcategoria que llegue, pq llega como objeto nuevo
    // Debe llegar como id_subcategoria si es que existe (asi se mergea), y si no el objeto nuevo a si se persiste.
    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "subcategoria_id")
    private Subcategoria subcategoria;

    private int cantidad;

    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "unidad_medida_id")
    private UnidadMedida unidadMedida;

    // Para planificar las rutas con la capacidad de los camiones. Opcionales: si faltan, logística los estima.
    @Column(name = "peso_kg_por_unidad")
    private Double pesoKgPorUnidad;

    @Column(name = "volumen_m3_por_unidad")
    private Double volumenM3PorUnidad;

    protected Bien() {}

    public Bien(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadMedida unidadMedida) {
        this.descripcion = descripcion;
        this.foto = foto;
        this.subcategoria = subcategoria;
        this.cantidad = cantidad;
        this.unidadMedida = unidadMedida;
    }

    //GETTERS
    public String getDescripcion() {
        return descripcion;
    }
    public String getFoto() {
        return foto;
    }
    public Subcategoria getSubcategoria() {
        return subcategoria;
    }
    public int getCantidad() {
        return cantidad;
    }
    public UnidadMedida getUnidadMedida() {
        return unidadMedida;
    }


    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setFoto(String foto) { this.foto = foto; }
    public void setSubcategoria(Subcategoria subcategoria) { this.subcategoria = subcategoria; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public void setUnidadMedida(UnidadMedida unidadMedida) { this.unidadMedida = unidadMedida; }
    public Double getPesoKgPorUnidad() { return pesoKgPorUnidad; }
    public void setPesoKgPorUnidad(Double pesoKgPorUnidad) { this.pesoKgPorUnidad = pesoKgPorUnidad; }
    public Double getVolumenM3PorUnidad() { return volumenM3PorUnidad; }
    public void setVolumenM3PorUnidad(Double volumenM3PorUnidad) { this.volumenM3PorUnidad = volumenM3PorUnidad; }

    public abstract boolean esDonable();

    public boolean esPerecedero() {
        return false;
    }

    public LocalDate getFechaDeVencimiento() {
        return null;
    }

    public boolean esUsable() {
        return false;
    }

    public Boolean estaUsado() {
        return null;
    }

    public Long getId() { return id; }

}
