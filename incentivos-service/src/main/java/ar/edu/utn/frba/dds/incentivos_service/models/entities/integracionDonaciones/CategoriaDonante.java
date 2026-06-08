package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

public enum CategoriaDonante {
    COLABORADOR, SOSTENEDOR, TRANSFORMADOR;

    public CategoriaDonante siguiente() {
        CategoriaDonante[] valores = values();
        int sig = this.ordinal() + 1;
        return sig < valores.length ? valores[sig] : this;
    }
}
