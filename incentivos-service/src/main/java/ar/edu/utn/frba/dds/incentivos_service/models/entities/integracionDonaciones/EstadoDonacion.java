package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

/**
 * Espejo local del estado de una donacion, tal como lo expone la API REST
 * del Servicio de Donaciones. Se mantiene una copia propia para no depender
 * en tiempo de compilacion del modelo de dominio de ese servicio.
 */
public enum EstadoDonacion {
    EN_DEPOSITO,
    ASIGNACION_REALIZADA,
    LISTO_PARA_ENTREGAR,
    EN_TRASLADO,
    ENTREGADA,
    ENTREGA_FALLIDA,
    VENCIDA
}
