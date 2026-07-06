package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public class EstadoEnTraslado extends EstadoDonacion {

    public EstadoEnTraslado() { this.tipo = EstadosDonacion.EN_TRASLADO; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("No se puede registrar en depósito desde en traslado");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        throw new IllegalStateException("No se puede realizar asignación desde en traslado");
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        throw new IllegalStateException("No se puede marcar como lista para entregar desde en traslado");
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        throw new IllegalStateException("La donación ya está en traslado");
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.ENTREGADA, null));
        donacion.setEstadoActual(new EstadoEntregado());
    }

    @Override
    public void registrarEntregaFallida(Donacion donacion, String justificacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.ENTREGA_FALLIDA, justificacion));
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), EstadosDonacion.ENTREGA_FALLIDA, EstadosDonacion.EN_DEPOSITO, null));
        donacion.setEstadoActual(new EstadoEnDeposito());
    }

    @Override
    public void marcarVencida(Donacion donacion, String justificacion) {
        throw new IllegalStateException("No se puede marcar como vencida desde en traslado");
    }
}
