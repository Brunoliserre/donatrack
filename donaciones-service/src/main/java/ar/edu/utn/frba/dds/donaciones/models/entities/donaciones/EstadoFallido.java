package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

public class EstadoFallido extends EstadoDonacion {

    public EstadoFallido() { this.tipo = EstadosDonacion.ENTREGA_FALLIDA; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }

    @Override
    public void registrarEntregaFallida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }

    @Override
    public void marcarVencida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("La donación está en estado fallido");
    }
}
