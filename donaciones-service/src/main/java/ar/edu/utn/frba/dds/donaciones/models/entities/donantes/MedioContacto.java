package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

public class MedioContacto {
    private TipoContacto tipo;
    private String detalle;
    
    public MedioContacto(TipoContacto tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public TipoContacto getTipo() {
        return tipo;
    }

    public String getDetalle() {
        return detalle;
    }

}