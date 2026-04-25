package donantes;

import java.util.ArrayList;
import java.util.List;

public abstract class Donante {
    protected String nombreRazonSocial;
    protected int documento;
    protected TipoDocumento tipoDocumento;
    protected List<MedioContacto> mediosContactos = new ArrayList<>();

    public Donante(String nombreRazonSocial, int documento, TipoDocumento tipoDocumento) {
        this.nombreRazonSocial = nombreRazonSocial;
        this.documento = documento;
        this.tipoDocumento = tipoDocumento;
    }

    public void agregarMedioContacto(MedioContacto medioContacto) {
        this.mediosContactos.add(medioContacto);
    }

    public String getNombreRazonSocial() {
        return nombreRazonSocial;
    }

    public int getDocumento() {
        return documento;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public List<MedioContacto> getMediosContactos() {
        return mediosContactos;
    }

    public MedioContacto obtenerMedioPredeterminado() {
        return mediosContactos.stream()
                .filter(m -> m.getEsPredeterminado())
                .findFirst()
                .orElse(null);
    }
}