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
        this.estadoActual = EstadoDonacion.EN_DEPOSITO;
        this.fechaDeAsignacion = null;
        this.esPerecedera = getPrimerBien().esPerecedero();
    }

    public void asignar(LocalDate fechaDeAsignacion){
        this.fechaDeAsignacion = fechaDeAsignacion;
    }

    public boolean estaAsignada(){
        return this.fechaDeAsignacion != null;
    }

    //PERECEDERO
    public boolean esPerecedera(){
        return this.esPerecedera;
    }

    public LocalDate fechaDeVencimiento(){
        return getPrimerBien().getFechaDeVencimiento();
    }


    //USO
    public boolean requiereEstadoDeUso(){
        return getPrimerBien().esUsable();
    }

    public Boolean tieneBienesUsados(){
        return getPrimerBien().estaUsado();
    }

    //CAMBIOS DE ESTADO
    public void registrarEnDeposito() {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.EN_DEPOSITO, null));
        estadoActual = EstadoDonacion.EN_DEPOSITO;
    }

    public void marcarAsignacionRealizada(AsignacionDonacion asignacion) {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.ASIGNACION_REALIZADA, null));
        this.asignacion = asignacion;
        estadoActual = EstadoDonacion.ASIGNACION_REALIZADA;
    }

    public void marcarListaParaEntregar() {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.LISTO_PARA_ENTREGAR, null));
        estadoActual = EstadoDonacion.LISTO_PARA_ENTREGAR;
    }

    public void marcarEnTraslado() {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.EN_TRASLADO, null));
        estadoActual = EstadoDonacion.EN_TRASLADO;
    }

    public void confirmarEntrega() {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.ENTREGADA, null));
        estadoActual = EstadoDonacion.ENTREGADA;
    }

    public void registrarEntregaFallida(String justificacion) {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.ENTREGA_FALLIDA, justificacion));
        estadoActual = EstadoDonacion.ENTREGA_FALLIDA;
        registrarEnDeposito();
    }

    public void marcarVencida(String justificacion) {
        historialEstados.add(new CambioEstado(LocalDate.now(), estadoActual, EstadoDonacion.VENCIDA, justificacion));
        estadoActual = EstadoDonacion.VENCIDA;
    }

    //GETTERS
    public EstadoDonacion getEstadoActual() {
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
     * Nombre de la entidad beneficiaria a la que fue asignada esta donacion,
     * o null si todavia no tiene asignacion. Se expone como dato plano (en vez
     * del grafo de objetos completo) para que otros servicios -como Incentivos-
     * puedan consumirlo via API sin acoplarse al modelo de dominio.
     */
    public String getEntidadBeneficiariaDestino() {
        if (asignacion == null || asignacion.getNecesidad() == null) {
            return null;
        }
        EntidadBeneficiaria entidad = asignacion.getNecesidad().getEntidadBeneficiaria();
        return entidad != null ? entidad.getRazonSocial() : null;
    }
}

