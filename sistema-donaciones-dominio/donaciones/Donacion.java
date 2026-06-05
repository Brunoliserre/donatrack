package donaciones;
import bienes.*;
import categorias.Subcategoria;
import java.time.LocalDate;
import java.util.*;

public class Donacion {
    private List<Bien> bienes = new ArrayList<>();
    private LocalDate fechaDeAsignacion;
    private EstadoDonacion estadoActual;
    private List<CambioEstado> historialEstados = new ArrayList<>();
    private AsignacionDonacion asignacion;


    public Donacion(List<Bien> bienes){
        this.bienes = bienes;
        this.estadoActual = EstadoDonacion.EN_DEPOSITO;
        this.fechaDeAsignacion = null;
    }

    public void asignar(LocalDate fechaDeAsignacion){
        this.fechaDeAsignacion = fechaDeAsignacion;
    }

    public boolean estaAsignada(){
        return this.fechaDeAsignacion != null;
    }

    //PERECEDERO
    public boolean esPerecedera(){
        return this.getPrimerBien().esPerecedero();
    }

    public LocalDate fechaDeVencimiento(){
        return getPrimerBien().getFechaVencimiento(); //ver caso de error
    }


    //USO
    public boolean requiereEstadoDeUso(){
        return getPrimerBien().esUsable();
    }

    public Boolean tieneBienesUsados(){
        return getPrimerBien().esUsado();
    }


    //CAMBIOS DE ESTADO
    public void registrarEnDeposito() {
        CambioEstado cambio = new CambioEstado(
                LocalDate.now(),
                this.estadoActual,
                EstadoDonacion.EN_DEPOSITO,
                null
        );
        this.historialEstados.add(cambio);
        this.estadoActual = EstadoDonacion.EN_DEPOSITO;
    }

    public void marcarAsignacionRealizada(AsignacionDonacion asignacion) {
        CambioEstado cambio = new CambioEstado(
                LocalDate.now(),
                this.estadoActual,
                EstadoDonacion.ASIGNACION_REALIZADA,
                null
        );
        this.historialEstados.add(cambio);
        this.asignacion = asignacion;
        this.estadoActual = EstadoDonacion.ASIGNACION_REALIZADA;
    }

    public void marcarListaParaEntregar() {
        CambioEstado cambio = new CambioEstado(
                LocalDate.now(),
                this.estadoActual,
                EstadoDonacion.LISTO_PARA_ENTREGAR,
                null
        );
        this.historialEstados.add(cambio);
        this.estadoActual = EstadoDonacion.LISTO_PARA_ENTREGAR;
    }

    public void marcarEnTraslado() {
        CambioEstado cambio = new CambioEstado(
                LocalDate.now(),
                this.estadoActual,
                EstadoDonacion.EN_TRASLADO,
                null
        );
        this.historialEstados.add(cambio);
        this.estadoActual = EstadoDonacion.EN_TRASLADO;
    }

    public void confirmarEntrega() {
        CambioEstado cambio = new CambioEstado(
            LocalDate.now(),
            this.estadoActual,
            EstadoDonacion.ENTREGADA,
            null
        );
        this.historialEstados.add(cambio);
        this.estadoActual = EstadoDonacion.ENTREGADA;
    }

    public void registrarEntregaFallida(String justificacion) {
        CambioEstado cambio = new CambioEstado(
                LocalDate.now(),
                this.estadoActual,
                EstadoDonacion.ENTREGA_FALLIDA,
                justificacion
        );
        this.historialEstados.add(cambio);
        this.estadoActual = EstadoDonacion.ENTREGA_FALLIDA;
        this.registrarEnDeposito();
    }

    public void marcarVencida(String justificacion) {
        CambioEstado cambio = new CambioEstado(
                LocalDate.now(),
                this.estadoActual,
                EstadoDonacion.VENCIDA,
                justificacion
        );
        this.historialEstados.add(cambio);
        this.estadoActual = EstadoDonacion.VENCIDA;
    }


    //GETTERS
    public LocalDate getFechaDeAsignacion(){
        return this.fechaDeAsignacion;
    }

    public Bien getPrimerBien(){
        return this.bienes.get(0);
    }

    public List<Bien> getBienes(){
        return this.bienes;
    }

    public Subcategoria getSubcategoria(){
        return getPrimerBien().getSubcategoria();
    }

    public int getCantidad(){
        return this.bienes.stream().mapToInt(bien -> bien.getCantidad()).sum();
    }
}  
