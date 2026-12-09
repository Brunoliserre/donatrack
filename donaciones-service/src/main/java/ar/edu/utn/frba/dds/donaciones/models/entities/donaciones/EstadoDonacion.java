package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public abstract class EstadoDonacion {
    protected EstadosDonacion tipo;

    public abstract void registrarEnDeposito(Donacion donacion);
    public abstract void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion);
    public abstract void marcarListaParaEntregar(Donacion donacion);
    public abstract void marcarEnTraslado(Donacion donacion);
    public abstract void confirmarEntrega(Donacion donacion);
    public abstract void registrarEntregaFallida(Donacion donacion, String justificacion);
    public abstract void marcarVencida(Donacion donacion, String justificacion);

    protected final void volverADepositoPorFallo(Donacion donacion, String justificacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.ENTREGA_FALLIDA, justificacion));
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), EstadosDonacion.ENTREGA_FALLIDA, EstadosDonacion.EN_DEPOSITO, null));
        donacion.limpiarAsignacion();
        donacion.setEstadoActual(new EstadoEnDeposito());
    }

    public EstadosDonacion getTipo() { return tipo; }
}
