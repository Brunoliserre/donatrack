package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

public abstract class EstadoDonacion {
    protected EstadosDonacion tipo;

    public abstract void registrarEnDeposito(Donacion donacion);
    public abstract void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion);
    public abstract void marcarListaParaEntregar(Donacion donacion);
    public abstract void marcarEnTraslado(Donacion donacion);
    public abstract void confirmarEntrega(Donacion donacion);
    public abstract void registrarEntregaFallida(Donacion donacion, String justificacion);
    public abstract void marcarVencida(Donacion donacion, String justificacion);

    public EstadosDonacion getTipo() { return tipo; }
}
