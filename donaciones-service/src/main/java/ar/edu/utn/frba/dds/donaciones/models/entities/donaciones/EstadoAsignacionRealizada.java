package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public class EstadoAsignacionRealizada extends EstadoDonacion {

    public EstadoAsignacionRealizada() { this.tipo = EstadosDonacion.ASIGNACION_REALIZADA; }

    @Override
    public void registrarEnDeposito(Donacion donacion) {
        throw new IllegalStateException("No se puede registrar en depósito desde asignación realizada");
    }

    @Override
    public void marcarAsignacionRealizada(Donacion donacion, AsignacionDonacion asignacion) {
        throw new IllegalStateException("Ya se realizó una asignación para esta donación");
    }

    @Override
    public void marcarListaParaEntregar(Donacion donacion) {
        donacion.agregarCambioEstado(new CambioEstado(LocalDate.now(), this.tipo, EstadosDonacion.LISTO_PARA_ENTREGAR, null));
        donacion.setEstadoActual(new EstadoListaParaEntregar());
    }

    @Override
    public void marcarEnTraslado(Donacion donacion) {
        throw new IllegalStateException("No se puede iniciar traslado desde asignación realizada");
    }

    @Override
    public void confirmarEntrega(Donacion donacion) {
        throw new IllegalStateException("No se puede confirmar entrega desde asignación realizada");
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
