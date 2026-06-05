package donantes;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

class Donante {
    protected String nombreRazonSocial;
    protected int documento;
    protected TipoDocumento tipoDocumento;
    protected List<MedioContacto> mediosContactos = new ArrayList<>();
    protected MedioContacto medioContactoPredeterminado;
    protected LocalDate fechaNacimiento;
    protected String direccion;
    protected String genero;
    protected TipoDonante tipoDonante;
    protected TipoJuridico tipoJuridico;
    protected List<Representante> representantes = new ArrayList<>();
    private String rubro;

    public Donante(String nombreRazonSocial, int documento, TipoDocumento tipoDocumento, TipoDonante tipoDonante) {
        this.nombreRazonSocial = nombreRazonSocial;
        this.documento = documento;
        this.tipoDocumento = tipoDocumento;
        this.tipoDonante = tipoDonante;
    }

    public int getEdad() {
        if (fechaNacimiento == null ) return 0;
        LocalDate hoy = LocalDate.now();
        int edad = hoy.getYear() - fechaNacimiento.getYear();
        if (MonthDay.now().isBefore(MonthDay.from(fechaNacimiento))) {
            edad--;
        }
        return edad;
    }

    public void agregarMedioContacto(MedioContacto medioContacto) {
        this.mediosContactos.add(medioContacto);
    }

    public void agregarMedioContactoPredeterminado(MedioContacto medioContacto){
        this.medioContactoPredeterminado = medioContacto;
    }

    public String getnombreRazonSocial() {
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

    public TipoDonante getTipoDonante() {
        return tipoDonante;
    }

    public TipoJuridico getTipo() {
        return tipoJuridico;
    }

    public String getRubro() {
        return rubro;
    }

    public List<Representante> getRepresentantes() {
        return representantes;
    }

    public void agregarRepresentante(Representante representante) {
        this.representantes.add(representante);
    }
}