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
    BIENVENIDA_DONANTE
}
