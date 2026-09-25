package ar.edu.utn.frba.dds.donaciones.models.entities.categorias;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "SubCategorias")
public class Subcategoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "subcategoria_id")
    private Long id;

    private String nombre;

    // cascade PERSIST/MERGE porque hoy la API recibe la Subcategoria embebida en el JSON
    // (no hay un endpoint de catalogo con lookup por id todavia). Pendiente de revisar
    // junto con el resto del equipo: esto puede duplicar filas si dos requests mandan
    // "la misma" subcategoria con distinto Java object.
    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(name = "es_perecedera")
    private boolean esPerecedera;

    protected Subcategoria() {}

    public Subcategoria(String nombre, Categoria categoria, boolean esPerecedera){
        this.categoria = categoria;
        this.nombre = nombre;
        this.esPerecedera = esPerecedera;
    }

    public String getNombre() {
        return nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public boolean esUsable(){
        return categoria.sabeEstado();
    }

    public boolean esPerecedera(){
        return this.esPerecedera;
    }

    public Long getId() { return id; }
}
