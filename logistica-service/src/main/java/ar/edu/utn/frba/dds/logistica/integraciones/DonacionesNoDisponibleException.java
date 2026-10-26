package ar.edu.utn.frba.dds.logistica.integraciones;

/** Donaciones no respondió (o rechazó) un aviso que no puede perderse. Se responde 503: la acción se puede reintentar. */
public class DonacionesNoDisponibleException extends RuntimeException {
    public DonacionesNoDisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
