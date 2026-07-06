package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

public class EstadoVencida extends EstadoDonacion {

    public EstadoVencida() { this.tipo = EstadosDonacion.VENCIDA; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("La donación está vencida");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        throw new IllegalStateException("La donación está vencida");
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        throw new IllegalStateException("La donación está vencida");
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        throw new IllegalStateException("La donación está vencida");
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        throw new IllegalStateException("La donación está vencida");
    }

    @Override
    public void registrarEntregaFallida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("La donación está vencida");
    }

    @Override
    public void marcarVencida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("La donación está vencida");
    }
}
