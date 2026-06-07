package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Representante;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class EntidadBeneficiaria {
    private Long id;
    private String razonSocial;
    private String direccion;
    private List<Representante> representantes = new ArrayList<>();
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
        this.representantes.add(representante);
    }

    public void registrarNecesidad(Necesidad necesidad) {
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

    public List<Necesidad> getNecesidades() {
        return necesidades;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
}