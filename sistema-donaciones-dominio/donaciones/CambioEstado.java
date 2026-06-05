package donaciones;

import java.time.LocalDate;

public class CambioEstado {
    private LocalDate fechaHora;
    private EstadoDonacion estadoAnterior;
    private EstadoDonacion estadoNuevo;
    private String justificacion;

    public CambioEstado(LocalDate fechaHora, EstadoDonacion estadoAnterior, EstadoDonacion estadoNuevo, String justificacion) {
        this.fechaHora = fechaHora;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.justificacion = justificacion;
    }
}
