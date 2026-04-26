package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import java.util.ArrayList;
import java.util.List;

public abstract class Donante {
    protected String nombreRazonSocial;
    protected int documento;
    protected TipoDocumento tipoDocumento;
    protected List<MedioContacto> mediosContactos = new ArrayList<>();
    protected MedioContacto medioContactoPredeterminado;

    public Donante(String nombreRazonSocial, int documento, TipoDocumento tipoDocumento) {
        this.nombreRazonSocial = nombreRazonSocial;
        this.documento = documento;
        this.tipoDocumento = tipoDocumento;
    }

    public void agregarMedioContacto(MedioContacto medioContacto) {
        this.mediosContactos.add(medioContacto);
    }

    public void agregarMedioContactoPredeterminado(MedioContacto medioContacto){
        this.medioContactoPredeterminado = medioContacto;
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
        return this.medioContactoPredeterminado;
        // return mediosContactos.stream()
        //         .filter(m -> m.getEsPredeterminado())
        //         .findFirst()
        //         .orElse(null);
    }

    public void setNombreRazonSocial(String nombreRazonSocial){
        this.nombreRazonSocial = nombreRazonSocial;
    }
}