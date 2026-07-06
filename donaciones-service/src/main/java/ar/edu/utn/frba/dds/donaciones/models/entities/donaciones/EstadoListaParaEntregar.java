package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public class EstadoListaParaEntregar extends EstadoDonacion {

    public EstadoListaParaEntregar() { this.tipo = EstadosDonacion.LISTO_PARA_ENTREGAR; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("No se puede registrar en depósito desde lista para entregar");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        throw new IllegalStateException("No se puede realizar asignación desde lista para entregar");
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        throw new IllegalStateException("La donación ya está lista para entregar");
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.EN_TRASLADO, null));
        donacion.setEstadoActual(new EstadoEnTraslado());
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        throw new IllegalStateException("No se puede confirmar entrega desde lista para entregar");
    }

    @Override
    public void registrarEntregaFallida(Donacion donacion, String justificacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.ENTREGA_FALLIDA, justificacion));
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), EstadosDonacion.ENTREGA_FALLIDA, EstadosDonacion.EN_DEPOSITO, null));
        donacion.setEstadoActual(new EstadoEnDeposito());
    }

    @Override
    public void marcarVencida(Donacion donacion, String justificacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.VENCIDA, justificacion));
        donacion.setEstadoActual(new EstadoVencida());
    }
}
