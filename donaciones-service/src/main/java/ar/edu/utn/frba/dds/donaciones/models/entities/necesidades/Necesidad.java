package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Necesidades")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo_necesidad")
public abstract class Necesidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "necesidad_id")
    private Long id;

    // cascade PERSIST/MERGE: mismo motivo que en Bien, la API recibe la Subcategoria embebida.
    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "subcategoria_id")
    private Subcategoria subcategoria;

    private String descripcion;

    @Column(name = "cantidad_requerida")
    private int cantidadRequerida;

    @OneToMany(mappedBy = "necesidad", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AsignacionDonacion> asignaciones = new ArrayList<>();

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "entidad_beneficiaria_id")
    private EntidadBeneficiaria entidadBeneficiaria;

    protected Necesidad() {}

    public Necesidad(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.cantidadRequerida = cantidadRequerida;
    }

    public abstract boolean fueSatisfecha();

    /** Lo recibido que cuenta para esta necesidad (en una recurrente, solo lo del período actual). */
    public abstract int cantidadRecibida();

    /** Excluye donaciones cuya entrega falló o se vencieron, para no contar cobertura perdida. */
    protected boolean cuentaParaCobertura(AsignacionDonacion asignacion) {
        if (asignacion == null || asignacion.getDonacion() == null) return false;
        EstadoDonacion estado = asignacion.getDonacion().getEstado();
        if (estado == null) return true;
        EstadosDonacion tipo = estado.getTipo();
        return tipo != EstadosDonacion.ENTREGA_FALLIDA && tipo != EstadosDonacion.VENCIDA;
    }

    /** Se publican en la API para que donantes y entidades vean qué falta (no se guardan: se calculan). */
    @JsonProperty("satisfecha")
    public boolean isSatisfecha() {
        return fueSatisfecha();
    }

    @JsonProperty("cantidadRecibida")
    public int getCantidadRecibidaPublicada() {
        return cantidadRecibida();
    }

    /** La entidad no se serializa entera (tiene la lista de necesidades): solo lo que hace falta para mostrarla. */
    @JsonProperty("entidadBeneficiariaId")
    public Long getEntidadBeneficiariaId() {
        return entidadBeneficiaria == null ? null : entidadBeneficiaria.getId();
    }

    @JsonProperty("entidadBeneficiariaNombre")
    public String getEntidadBeneficiariaNombre() {
        return entidadBeneficiaria == null ? null : entidadBeneficiaria.getRazonSocial();
    }

    @JsonProperty("cantidadPendiente")
    public int getCantidadPendiente() {
        return Math.max(0, cantidadRequerida - cantidadRecibida());
    }

    public void asignarDonacion(Donacion donacion, LocalDate fechaDeAsingacion) {
        cumpleRequisitos(donacion);
        donacion.asignar(fechaDeAsingacion);
        registrarAsignacionParcial(new AsignacionDonacion(donacion, this, null, fechaDeAsingacion));
    }

    public void registrarAsignacionParcial(AsignacionDonacion asignacion) {
        this.asignaciones.add(asignacion);
    }

    public boolean cumpleRequisitos(Donacion donacion) {
        if (donacion.getSubcategoria() != this.subcategoria) {
            throw new Error("La donacion no puede asignarse, no pertenece a la subcategoria requerida");
        }
        if (this.fueSatisfecha()) {
            throw new Error("La donacion no puede asignarse, la necesidad ya esta satisfecha");
        }
        return true;
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public int getCantidadRequerida() {
        return this.cantidadRequerida;
    }

    public List<AsignacionDonacion> getAsignaciones() {
        return this.asignaciones;
    }

    @JsonIgnore
    public EntidadBeneficiaria getEntidadBeneficiaria() {
        return entidadBeneficiaria;
    }

    public void setEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria) {
        this.entidadBeneficiaria = entidadBeneficiaria;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public void setSubcategoria(Subcategoria subcategoria) { this.subcategoria = subcategoria; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setCantidadRequerida(int cantidadRequerida) { this.cantidadRequerida = cantidadRequerida; }
}
