package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

/**
 * Reconstruye el objeto de comportamiento EstadoDonacion (patron State) a partir
 * del enum persistido en Donaciones.estado_actual. Los objetos Estado* nunca se
 * persisten: solo existen en memoria durante el ciclo de vida de la entidad cargada.
 */
final class EstadoDonacionFactory {

    private EstadoDonacionFactory() {}

    static EstadoDonacion crear(EstadosDonacion tipo) {
        if (tipo == null) return null;
        return switch (tipo) {
            case EN_DEPOSITO -> new EstadoEnDeposito();
            case ASIGNACION_REALIZADA -> new EstadoAsignacionRealizada();
            case LISTO_PARA_ENTREGAR -> new EstadoListaParaEntregar();
            case EN_TRASLADO -> new EstadoEnTraslado();
            case ENTREGADA -> new EstadoEntregado();
            case ENTREGA_FALLIDA -> new EstadoFallido();
            case VENCIDA -> new EstadoVencida();
        };
    }
}
