package ar.edu.utn.frba.dds.notificaciones.models;

import java.time.LocalDate;

public class Notificacion {

    private String destinatario;
    private String mensaje;
    private TipoEvento tipoEvento;
    private TipoMedio tipoMedio;
    private EstadoNotificacion estado;
    private LocalDate fechaCreacion;
    private LocalDate fechaEnvio;

    public Notificacion(String destinatario, String mensaje, TipoEvento tipoEvento, TipoMedio tipoMedio) {
        this.destinatario = destinatario;
        this.mensaje = mensaje;
        this.tipoEvento = tipoEvento;
        this.tipoMedio = tipoMedio;
        this.estado = EstadoNotificacion.PENDIENTE;
        this.fechaCreacion = LocalDate.now();
    }

    public void marcarCompletada() {
        this.estado = EstadoNotificacion.COMPLETADA;
        this.fechaEnvio = LocalDate.now();
    }

    public String getDestinatario()       { return destinatario; }
    public String getMensaje()            { return mensaje; }
    public TipoEvento getTipoEvento()     { return tipoEvento; }
    public TipoMedio getTipoMedio()       { return tipoMedio; }
    public EstadoNotificacion getEstado() { return estado; }
    public LocalDate getFechaCreacion()   { return fechaCreacion; }
    public LocalDate getFechaEnvio()      { return fechaEnvio; }
}
