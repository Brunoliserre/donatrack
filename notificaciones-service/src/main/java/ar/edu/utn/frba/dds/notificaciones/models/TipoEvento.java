package ar.edu.utn.frba.dds.notificaciones.models;

public enum TipoEvento {
    DONANTE_INACTIVO,
    DONACION_ASIGNADA_ENTIDAD,
    DONACION_ASIGNADA_DONANTE,
    ENTREGA_CONFIRMADA,
    MISION_CUMPLIDA,
    CAMBIO_CATEGORIA,
    INICIO_RUTA,
    ENTREGA_EXITOSA,
    ENTREGA_FALLIDA,
    /** Alta de un donante hecha por la administración en el depósito: correo para que acceda por primera vez. */
    BIENVENIDA_DONANTE,
    /** Link para elegir una contraseña nueva (lo pide la persona desde el login). */
    RECUPERAR_CONTRASENA;

    /** Asunto del correo: los avisos comunes comparten uno; los de la cuenta dicen de qué se tratan. */
    public String asunto() {
        return switch (this) {
            case BIENVENIDA_DONANTE -> "Te damos la bienvenida a DonaTrack";
            case RECUPERAR_CONTRASENA -> "Restablecé tu contraseña de DonaTrack";
            default -> "DonaTrack - Notificación";
        };
    }
}
