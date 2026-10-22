package ar.edu.utn.frba.dds.donaciones.models.entities.donantes;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "Medio_Contacto", indexes = {
        @Index(name = "idx_medio_contacto_tipo_detalle", columnList = "tipo, detalle")
})
public class MedioContacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "medio_contacto_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoContacto tipo;

    private String detalle;

    @Column(name = "es_predeterminado")
    private boolean esPredeterminado;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "donante_id")
    private Donante donante;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "representante_id")
    private Representante representante;

    public MedioContacto() {}

    public MedioContacto(TipoContacto tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public TipoContacto getTipo() { return tipo; }
    public void setTipo(TipoContacto tipo) { this.tipo = tipo; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public boolean isEsPredeterminado() { return esPredeterminado; }
    public void setEsPredeterminado(boolean esPredeterminado) { this.esPredeterminado = esPredeterminado; }

    public Donante getDonante() { return donante; }
    public void setDonante(Donante donante) { this.donante = donante; }

    public Representante getRepresentante() { return representante; }
    public void setRepresentante(Representante representante) { this.representante = representante; }

    public Long getId() { return id; }
}
