package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.Hibernate;

import java.time.YearMonth;
import java.util.List;

@Entity
@Table(name = "Misiones")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo_mision")
public abstract class Mision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mision_id")
    private Long id;

    private String nombre;
    private int objetivo;

    @Column(name = "orden_secuencial")
    private int ordenSecuencial;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria_donante")
    private CategoriaDonante categoriaDonante;

    // Catalogo de misiones/insignias: hoy se recrea en memoria en cada boot (CatalogoMisiones),
    // por eso cascade PERSIST/MERGE para que se guarden solas la primera vez.
    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "insignia_asociada_id")
    private Insignia insigniaAsociada;

    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "siguiente_mision_id")
    private Mision siguiente;

    protected Mision() {}

    public Mision(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente) {
        this.nombre = nombre;
        this.objetivo = objetivo;
        this.ordenSecuencial = ordenSecuencial;
        this.categoriaDonante = categoriaDonante;
        this.insigniaAsociada = insigniaAsociada;
        this.siguiente = siguiente;
    }

    public abstract int calcularProgreso(List<ResumenDonacion> resumenes);

    /**
     * El progreso visto desde un mes dado. Al reproducir el historial, la referencia es el mes de la donación que se
     * está procesando (no hoy); solo importa en las misiones que dependen del tiempo, como la racha.
     */
    public int calcularProgreso(List<ResumenDonacion> resumenes, YearMonth referencia) {
        return calcularProgreso(resumenes);
    }

    /** El tipo de misión tal como se guarda (RACHA, COMPLETITUD, HABIL_DONADOR, DONACIONES_EXITOSAS). */
    public String getTipo() {
        DiscriminatorValue valor = Hibernate.getClass(this).getAnnotation(DiscriminatorValue.class);
        return valor != null ? valor.value() : getClass().getSimpleName();
    }

    /** El progreso que hay que alcanzar para cumplirla. Por defecto, el objetivo. */
    public int metaParaCumplir() {
        return objetivo;
    }

    // Getters
    public String getNombre() { return nombre; }
    public int getObjetivo() { return objetivo; }
    public CategoriaDonante getCategoriaDonante() { return categoriaDonante; }
    public Insignia getInsigniaAsociada() { return insigniaAsociada; }
    public int getOrdenSecuencial() { return ordenSecuencial; }
    public Mision getSiguiente() { return siguiente; }
    public Long getId() { return id; }

}