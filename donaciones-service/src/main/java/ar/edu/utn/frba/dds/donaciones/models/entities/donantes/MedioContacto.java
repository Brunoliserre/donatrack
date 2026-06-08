package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

public class MedioContacto {
    private TipoContacto tipo;
    private String detalle;

    public MedioContacto() {}

    public MedioContacto(TipoContacto tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public TipoContacto getTipo() { return tipo; }
    public void setTipo(TipoContacto tipo) { this.tipo = tipo; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
}
