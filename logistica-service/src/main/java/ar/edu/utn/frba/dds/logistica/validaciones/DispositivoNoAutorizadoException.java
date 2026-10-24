package ar.edu.utn.frba.dds.logistica.validaciones;

/**
 * El reporte GPS no viene de un dispositivo autenticado. El mensaje es siempre el mismo: no dice si el dispositivo
 * existe o si la clave estaba mal.
 */
public class DispositivoNoAutorizadoException extends RuntimeException {
    public DispositivoNoAutorizadoException() {
        super("Dispositivo GPS o clave inválidos");
    }
}
