package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public class EstadoEnDeposito extends EstadoDonacion {

    public EstadoEnDeposito() { this.tipo = EstadosDonacion.EN_DEPOSITO; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("La donación ya se encuentra en depósito");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.ASIGNACION_REALIZADA, null));
        donacion.setAsignacion(asignacion);
        donacion.setEstadoActual(new EstadoAsignacionRealizada());
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        throw new IllegalStateException("No se puede marcar como lista para entregar desde depósito");
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        throw new IllegalStateException("No se puede iniciar traslado desde depósito");
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        throw new IllegalStateException("No se puede confirmar entrega desde depósito");
    }

    @Override
    public void registrarEntregaFallida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("No se puede registrar entrega fallida desde depósito");
    }

    @Override
    public void marcarVencida(Donacion donacion, String justificacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.VENCIDA, justificacion));
        donacion.setEstadoActual(new EstadoVencida());
    }
}
