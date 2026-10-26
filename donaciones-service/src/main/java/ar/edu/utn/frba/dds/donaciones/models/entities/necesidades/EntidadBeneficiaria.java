package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Representante;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "Entidades_Beneficiarias")
public class EntidadBeneficiaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "entidad_beneficiaria_id")
    private Long id;

    @Column(name = "razon_social")
    private String razonSocial;

    private String direccion;

    // Ubicación de la dirección (Georef), para planificar las rutas. Null si no se pudo geocodificar.
    private Double latitud;
    private Double longitud;

    @OneToMany(mappedBy = "entidadBeneficiaria", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Representante> representantes = new ArrayList<>();

    @OneToMany(mappedBy = "entidadBeneficiaria", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Necesidad> necesidades = new ArrayList<>();

    public EntidadBeneficiaria() {}

    public EntidadBeneficiaria(String razonSocial, String direccion) {
        this.razonSocial = razonSocial;
        this.direccion = direccion;
    }

    public int cantidadDonacionesUltimoTrimestre() {
        LocalDate tresMesesAtras = LocalDate.now().minusMonths(3);
        return necesidades.stream()
                .flatMap(necesidad -> necesidad.getAsignaciones().stream())
                .filter(asignacion -> asignacion.getFechaConfirmacion() != null
                        && asignacion.getFechaConfirmacion().isAfter(tresMesesAtras))
                .mapToInt(asignacion -> asignacion.getDonacion().getCantidad())
                .sum();
    }

    public void agregarRepresentante(Representante representante) {
        representante.setEntidadBeneficiaria(this);
        this.representantes.add(representante);
    }

    public void registrarNecesidad(Necesidad necesidad) {
        necesidad.setEntidadBeneficiaria(this);
        this.necesidades.add(necesidad);
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getDireccion() {
        return direccion;
    }

    public List<Representante> getRepresentantes() {
        return representantes;
    }

    /** Lo usa Jackson al registrar la entidad: cada representante queda vinculado (sin esto se guardaba huérfano). */
    public void setRepresentantes(List<Representante> representantes) {
        // Misma lista (Hibernate la sigue por orphanRemoval): se vacía y se carga, no se reemplaza.
        if (representantes != this.representantes) {
            List<Representante> nuevos = representantes == null ? List.of() : new ArrayList<>(representantes);
            this.representantes.clear();
            this.representantes.addAll(nuevos);
        }
        this.representantes.forEach(representante -> representante.setEntidadBeneficiaria(this));
    }

    public List<Necesidad> getNecesidades() {
        return necesidades;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }
    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }
    public boolean tieneUbicacion() { return latitud != null && longitud != null; }
}