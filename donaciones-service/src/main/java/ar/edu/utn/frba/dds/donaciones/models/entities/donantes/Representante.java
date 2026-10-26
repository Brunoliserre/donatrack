package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Representantes")
public class Representante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "representante_id")
    private Long id;

    private String nombre;

    // Un Representante es de un Donante juridico O de una EntidadBeneficiaria, nunca ambos.
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "donante_id")
    private Donante donante;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "entidad_beneficiaria_id")
    private EntidadBeneficiaria entidadBeneficiaria;

    @OneToMany(mappedBy = "representante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MedioContacto> mediosContacto = new ArrayList<>();

    public Representante() {}

    public Representante(String nombre) {
        this.nombre = nombre;
    }

    public void agregarMedioContacto(MedioContacto medioContacto) {
        medioContacto.setRepresentante(this);
        this.mediosContacto.add(medioContacto);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public List<MedioContacto> getMediosContacto() { return mediosContacto; }
    public void setMediosContacto(List<MedioContacto> mediosContacto) {
        // Misma lista (Hibernate la sigue por orphanRemoval): se vacía y se carga, no se reemplaza.
        if (mediosContacto != this.mediosContacto) {
            List<MedioContacto> nuevos = mediosContacto == null ? List.of() : new ArrayList<>(mediosContacto);
            this.mediosContacto.clear();
            this.mediosContacto.addAll(nuevos);
        }
        this.mediosContacto.forEach(medio -> medio.setRepresentante(this));
    }

    public Donante getDonante() { return donante; }
    public void setDonante(Donante donante) { this.donante = donante; }

    public EntidadBeneficiaria getEntidadBeneficiaria() { return entidadBeneficiaria; }
    public void setEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria) { this.entidadBeneficiaria = entidadBeneficiaria; }

    public Long getId() { return id; }
}
