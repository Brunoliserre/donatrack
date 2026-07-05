package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;
import java.util.*;

public class Donacion {
    private Long id;
    private Donante donante;
    private List<Bien> bienes = new ArrayList<>();
    private LocalDate fechaDeAsignacion;
    private EstadoDonacion estadoActual;
    private List<CambioEstado> historialEstados = new ArrayList<>();
    private AsignacionDonacion asignacion;
    private boolean esPerecedera;

    public Donacion() {}

    public Donacion(List<Bien> bienes){
        this.bienes = bienes;
        this.estadoActual = new EstadoEnDeposito();
        this.fechaDeAsignacion = null;
        this.esPerecedera = getPrimerBien().esPerecedero();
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
    }

    void agregarCambioEstado(CambioEstado cambio) {
        this.historialEstados.add(cambio);
    }

    void setAsignacion(AsignacionDonacion asignacion) {
        this.asignacion = asignacion;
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

    public String getEntidadBeneficiariaDestino() {
        if (asignacion == null || asignacion.getNecesidad() == null) {
            return null;
        }
        EntidadBeneficiaria entidad = asignacion.getNecesidad().getEntidadBeneficiaria();
        return entidad != null ? entidad.getRazonSocial() : null;
    }
}
