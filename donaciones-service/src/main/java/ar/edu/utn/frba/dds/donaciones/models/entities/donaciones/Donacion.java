package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "Donaciones")
public class Donacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "donacion_id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "donante_id")
    private Donante donante;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "donacion_id")
    private List<Bien> bienes = new ArrayList<>();

    @Column(name = "fecha_asignacion")
    private LocalDate fechaDeAsignacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_actual")
    private EstadosDonacion estadoActualTipo;

    @Transient
    private EstadoDonacion estadoActual;

    @OneToMany(mappedBy = "donacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CambioEstado> historialEstados = new ArrayList<>();

    @OneToOne(mappedBy = "donacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private AsignacionDonacion asignacion;

    @Column(name = "es_perecedera")
    private boolean esPerecedera;

    protected Donacion() {}

    public Donacion(List<Bien> bienes){
        this.bienes = bienes;
        this.estadoActual = new EstadoEnDeposito();
        this.estadoActualTipo = this.estadoActual.getTipo();
        this.fechaDeAsignacion = null;
        this.esPerecedera = getPrimerBien().esPerecedero();
    }

    @PostLoad
    private void reconstruirEstado() {
        this.estadoActual = EstadoDonacionFactory.crear(this.estadoActualTipo);
    }

    public void asignar(LocalDate fechaDeAsignacion){
        this.fechaDeAsignacion = fechaDeAsignacion;
    }

    public boolean estaAsignada(){
        return this.fechaDeAsignacion != null;
    }

    public boolean esPerecedera(){
        return this.esPerecedera;
    }

    public LocalDate fechaDeVencimiento(){
        return getPrimerBien().getFechaDeVencimiento();
    }

    public boolean requiereEstadoDeUso(){
        return getPrimerBien().esUsable();
    }

    public Boolean tieneBienesUsados(){
        return getPrimerBien().estaUsado();
    }

    //CAMBIOS DE ESTADO - delegados al estado actual
    public void registrarEnDeposito() {
        estadoActual.registrarEnDeposito(this);
    }

    public void marcarAsignacionRealizada(AsignacionDonacion asignacion) {
        estadoActual.marcarAsignacionRealizada(this, asignacion);
    }

    public void marcarListaParaEntregar() {
        estadoActual.marcarListaParaEntregar(this);
    }

    public void marcarEnTraslado() {
        estadoActual.marcarEnTraslado(this);
    }

    public void confirmarEntrega() {
        estadoActual.confirmarEntrega(this);
    }

    public void registrarEntregaFallida(String justificacion) {
        estadoActual.registrarEntregaFallida(this, justificacion);
    }

    public void marcarVencida(String justificacion) {
        estadoActual.marcarVencida(this, justificacion);
    }

    //Metodos llamados por los estados para modificar el objeto
    void setEstadoActual(EstadoDonacion estado) {
        this.estadoActual = estado;
        this.estadoActualTipo = estado.getTipo();
    }

    void agregarCambioEstado(CambioEstado cambio) {
        cambio.setDonacion(this);
        this.historialEstados.add(cambio);
    }

    void setAsignacion(AsignacionDonacion asignacion) {
        this.asignacion = asignacion;
    }

    void limpiarAsignacion() {
        if (this.asignacion != null) {
            if (this.asignacion.getNecesidad() != null) {
                this.asignacion.getNecesidad().getAsignaciones().remove(this.asignacion);
            }
            this.asignacion = null;
        }
        this.fechaDeAsignacion = null;
    }

    //GETTERS
    public EstadoDonacion getEstado() {
        return estadoActual;
    }

    public LocalDate getFechaDeAsignacion(){
        return this.fechaDeAsignacion;
    }

    public Bien getPrimerBien(){
        return this.bienes.getFirst();
    }

    public List<Bien> getBienes(){
        return this.bienes;
    }

    public Subcategoria getSubcategoria(){
        return getPrimerBien().getSubcategoria();
    }

    public int getCantidad(){
        return this.bienes.stream().mapToInt(Bien::getCantidad).sum();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public List<CambioEstado> getHistorialEstados() { return historialEstados; }
    public Donante getDonante() { return donante; }
    public void setDonante(Donante donante) { this.donante = donante; }

    @JsonIgnore
    public AsignacionDonacion getAsignacion() {
        return asignacion;
    }

    /**
     * Peso total para planificar: cantidad × peso por unidad de cada bien. Null si algún bien no lo informa (logística
     * estima en ese caso; mezclar datos reales con faltantes daría un total engañoso).
     */
    @JsonProperty("pesoTotalKg")
    public Double getPesoTotalKg() {
        return total(Bien::getPesoKgPorUnidad);
    }

    @JsonProperty("volumenTotalM3")
    public Double getVolumenTotalM3() {
        return total(Bien::getVolumenM3PorUnidad);
    }

    private Double total(java.util.function.Function<Bien, Double> porUnidad) {
        if (bienes == null || bienes.isEmpty() || bienes.stream().anyMatch(b -> porUnidad.apply(b) == null)) return null;
        return bienes.stream().mapToDouble(b -> b.getCantidad() * porUnidad.apply(b)).sum();
    }

    /** La entidad a la que va la donación, con lo que logística necesita para llevarla. Null si no está asignada. */
    public record EntidadDestino(Long id, String razonSocial, String direccion, Double latitud, Double longitud) { }

    @JsonProperty("entidadDestino")
    public EntidadDestino getEntidadDestino() {
        if (asignacion == null || asignacion.getNecesidad() == null) return null;
        EntidadBeneficiaria entidad = asignacion.getNecesidad().getEntidadBeneficiaria();
        return entidad == null ? null : new EntidadDestino(entidad.getId(), entidad.getRazonSocial(),
                entidad.getDireccion(), entidad.getLatitud(), entidad.getLongitud());
    }

    public String getEntidadBeneficiariaDestino() {
        if (asignacion == null || asignacion.getNecesidad() == null) {
            return null;
        }
        EntidadBeneficiaria entidad = asignacion.getNecesidad().getEntidadBeneficiaria();
        return entidad != null ? entidad.getRazonSocial() : null;
    }
}
