package donantes;

public class MedioContacto {
    private TipoContacto tipo;
    private String detalle;
    private boolean esPredeterminado;

    public MedioContacto(TipoContacto tipo, String detalle, boolean esPredeterminado) {
        this.tipo = tipo;
        this.detalle = detalle;
        this.esPredeterminado = esPredeterminado;
    }

    public TipoContacto getTipo() {
        return tipo;
    }

    public String getDetalle() {
        return detalle;
    }

    public boolean EsPredeterminado() {
        return esPredeterminado;
    }
}