package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import java.util.ArrayList;
import java.util.List;

public class Juridico extends Donante {
    private TipoJuridico tipo;
    private String rubro;
    private List<Representante> representantes = new ArrayList<>();

    public Juridico() {}

    public Juridico(String nombreRazonSocial, long documento, TipoDocumento tipoDocumento,
                    TipoJuridico tipo, String rubro) {
        super(nombreRazonSocial, documento, tipoDocumento);
        this.tipo = tipo;
        this.rubro = rubro;
    }

    public void agregarRepresentante(Representante representante) {
        this.representantes.add(representante);
    }

    public TipoJuridico getTipo() {
        return tipo;
    }

    public String getRubro() {
        return rubro;
    }

    public List<Representante> getRepresentantes() {
        return representantes;
    }

    public void setTipo(TipoJuridico tipo) { this.tipo = tipo; }
    public void setRubro(String rubro) { this.rubro = rubro; }
}