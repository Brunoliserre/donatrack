package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Donante {
    private Long id;
    protected String nombreRazonSocial;
    protected long documento;
    protected TipoDocumento tipoDocumento;
    protected List<MedioContacto> mediosContactos = new ArrayList<>();
    protected MedioContacto medioContactoPredeterminado;
    private LocalDate ultimaActividad = LocalDate.now();

    protected Donante() {}

    public Donante(String nombreRazonSocial, long documento, TipoDocumento tipoDocumento) {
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

    public long getDocumento() {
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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getUltimaActividad() { return ultimaActividad; }
    public void registrarActividad() { this.ultimaActividad = LocalDate.now(); }
    public void setDocumento(long documento) { this.documento = documento; }
    public void setTipoDocumento(TipoDocumento tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public void setMediosContactos(List<MedioContacto> mediosContactos) { this.mediosContactos = mediosContactos; }
    public void setMedioContactoPredeterminado(MedioContacto medioContactoPredeterminado) { this.medioContactoPredeterminado = medioContactoPredeterminado; }
}