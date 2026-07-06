package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

public class EstadoEntregado extends EstadoDonacion {

    public EstadoEntregado() { this.tipo = EstadosDonacion.ENTREGADA; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }

    @Override
    public void registrarEntregaFallida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }

    @Override
    public void marcarVencida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("La donación ya fue entregada");
    }
}
