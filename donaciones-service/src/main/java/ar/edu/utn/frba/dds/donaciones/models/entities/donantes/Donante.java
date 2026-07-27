package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

public class Donante {
    private Long id;
    private String nombreRazonSocial;
    private long documento;
    private TipoDocumento tipoDocumento;
    private List<MedioContacto> mediosContactos = new ArrayList<>();
    private MedioContacto medioContactoPredeterminado;
    private LocalDate ultimaActividad = LocalDate.now();
    private LocalDate fechaUltimaNotificacionInactividad;

    private TipoDonante tipoDonante;

    private LocalDate fechaNacimiento;
    private String direccion;
    private String genero;

    private TipoJuridico tipoJuridico;
    private String rubro;
    private List<Representante> representantes = new ArrayList<>();

    public Donante() {}

    public Donante(String nombreRazonSocial, long documento, TipoDocumento tipoDocumento, TipoDonante tipoDonante) {
        this.nombreRazonSocial = nombreRazonSocial;
        this.documento = documento;
        this.tipoDocumento = tipoDocumento;
        this.tipoDonante = tipoDonante;
    }

    public static Donante humano(String nombreRazonSocial, long documento, TipoDocumento tipoDocumento,
                                  LocalDate fechaNacimiento, String direccion, String genero) {
        Donante donante = new Donante(nombreRazonSocial, documento, tipoDocumento, TipoDonante.HUMANO);
        donante.fechaNacimiento = fechaNacimiento;
        donante.direccion = direccion;
        donante.genero = genero;
        return donante;
    }

    public static Donante juridico(String nombreRazonSocial, long documento, TipoDocumento tipoDocumento,
                                   TipoJuridico tipoJuridico, String rubro) {
        Donante donante = new Donante(nombreRazonSocial, documento, tipoDocumento, TipoDonante.JURIDICO);
        donante.tipoJuridico = tipoJuridico;
        donante.rubro = rubro;
        return donante;
    }

    public void agregarMedioContacto(MedioContacto medioContacto) {
        this.mediosContactos.add(medioContacto);
    }

    public void agregarMedioContactoPredeterminado(MedioContacto medioContacto){
        this.medioContactoPredeterminado = medioContacto;
    }

    public MedioContacto obtenerMedioPredeterminado() {
        return this.medioContactoPredeterminado;
    }

    public void agregarRepresentante(Representante representante) {
        this.representantes.add(representante);
    }

    public List<Donacion> donar(List<Bien> bienes) {
        CargaDonacion carga = new CargaDonacion(null, bienes);
        carga.setDonante(this);
        List<Donacion> donaciones = carga.segmentarDonaciones();
        donaciones.forEach(d -> d.setDonante(this));
        return donaciones;
    }

    public boolean esHumano() {
        return tipoDonante == TipoDonante.HUMANO;
    }

    public boolean esJuridico() {
        return tipoDonante == TipoDonante.JURIDICO;
    }

    public int getEdad() {
        if (fechaNacimiento == null) return 0;
        LocalDate hoy = LocalDate.now();
        int edad = hoy.getYear() - fechaNacimiento.getYear();
        if (MonthDay.now().isBefore(MonthDay.from(fechaNacimiento))) {
            edad--;
        }
        return edad;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombreRazonSocial() { return nombreRazonSocial; }
    public void setNombreRazonSocial(String nombreRazonSocial) { this.nombreRazonSocial = nombreRazonSocial; }
    public long getDocumento() { return documento; }
    public void setDocumento(long documento) { this.documento = documento; }
    public TipoDocumento getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(TipoDocumento tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public List<MedioContacto> getMediosContactos() { return mediosContactos; }
    public void setMediosContactos(List<MedioContacto> mediosContactos) { this.mediosContactos = mediosContactos; }
    public void setMedioContactoPredeterminado(MedioContacto medioContactoPredeterminado) { this.medioContactoPredeterminado = medioContactoPredeterminado; }
    public LocalDate getUltimaActividad() { return ultimaActividad; }
    public void setUltimaActividad(LocalDate ultimaActividad) { this.ultimaActividad = ultimaActividad; }
    public void registrarActividad() { this.ultimaActividad = LocalDate.now(); }

    public LocalDate getFechaUltimaNotificacionInactividad() { return fechaUltimaNotificacionInactividad; }
    public void setFechaUltimaNotificacionInactividad(LocalDate fechaUltimaNotificacionInactividad) { this.fechaUltimaNotificacionInactividad = fechaUltimaNotificacionInactividad; }

    public boolean tieneMasDe20DiasInactivo() {
        if (this.ultimaActividad == null) return false;
        return this.ultimaActividad.isBefore(LocalDate.now().minusDays(20));
    }

    public boolean necesitaNotificacionInactividad() {
        if (!tieneMasDe20DiasInactivo()) return false;
        if (this.fechaUltimaNotificacionInactividad == null) return true;
        return this.fechaUltimaNotificacionInactividad.isBefore(this.ultimaActividad);
    }

    public TipoDonante getTipoDonante() { return tipoDonante; }
    public void setTipoDonante(TipoDonante tipoDonante) { this.tipoDonante = tipoDonante; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public TipoJuridico getTipoJuridico() { return tipoJuridico; }
    public void setTipoJuridico(TipoJuridico tipoJuridico) { this.tipoJuridico = tipoJuridico; }
    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }
    public List<Representante> getRepresentantes() { return representantes; }
    public void setRepresentantes(List<Representante> representantes) { this.representantes = representantes; }
}
