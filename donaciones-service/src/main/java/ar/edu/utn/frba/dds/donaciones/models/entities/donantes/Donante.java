package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Donantes")
public class Donante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "donante_id")
    private Long id;

    @Column(name = "nombre_razon_social")
    private String nombreRazonSocial;

    private long documento;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento")
    private TipoDocumento tipoDocumento;

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MedioContacto> mediosContactos = new ArrayList<>();

    // El "predeterminado" se resuelve buscando en mediosContactos (ver esPredeterminado
    // en MedioContacto), no se persiste como columna propia.
    @Transient
    private MedioContacto medioContactoPredeterminado;

    private LocalDate ultimaActividad = LocalDate.now();

    @Column(name = "fecha_ultima_notificacion_inactividad")
    private LocalDate fechaUltimaNotificacionInactividad;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_donante")
    private TipoDonante tipoDonante;

    private LocalDate fechaNacimiento;
    private String direccion;
    private String genero;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_juridico")
    private TipoJuridico tipoJuridico;

    private String rubro;

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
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
        medioContacto.setDonante(this);
        this.mediosContactos.add(medioContacto);
    }

    public void agregarMedioContactoPredeterminado(MedioContacto medioContacto){
        medioContacto.setEsPredeterminado(true);
        agregarMedioContacto(medioContacto);
    }

    public MedioContacto obtenerMedioPredeterminado() {
        return this.mediosContactos.stream()
                .filter(MedioContacto::isEsPredeterminado)
                .findFirst()
                .orElse(null);
    }

    /** El primer correo entre sus medios de contacto (sea o no el predeterminado), o null si no tiene. */
    public String obtenerEmail() {
        return this.mediosContactos == null ? null : this.mediosContactos.stream()
                .filter(m -> m.getTipo() == TipoContacto.EMAIL && m.getDetalle() != null && !m.getDetalle().isBlank())
                .map(MedioContacto::getDetalle)
                .findFirst()
                .orElse(null);
    }

    public void agregarRepresentante(Representante representante) {
        representante.setDonante(this);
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
    /** Cada medio queda vinculado a este donante: la relación la guarda el medio (mappedBy), si no se persiste huérfano. */
    public void setMediosContactos(List<MedioContacto> mediosContactos) {
        // Misma lista (Hibernate la sigue por orphanRemoval): se vacía y se carga, no se reemplaza.
        if (mediosContactos != this.mediosContactos) {
            List<MedioContacto> nuevos = mediosContactos == null ? List.of() : new ArrayList<>(mediosContactos);
            this.mediosContactos.clear();
            this.mediosContactos.addAll(nuevos);
        }
        this.mediosContactos.forEach(medio -> medio.setDonante(this));
    }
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
    public void setRepresentantes(List<Representante> representantes) {
        // Misma lista (Hibernate la sigue por orphanRemoval): se vacía y se carga, no se reemplaza.
        if (representantes != this.representantes) {
            List<Representante> nuevos = representantes == null ? List.of() : new ArrayList<>(representantes);
            this.representantes.clear();
            this.representantes.addAll(nuevos);
        }
        this.representantes.forEach(representante -> representante.setDonante(this));
    }
}
