package ar.edu.utn.frba.dds.donaciones.models.entities.categorias;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "Categorias")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "categoria_id")
    private Long id;

    @Column(name = "sabe_estado")
    private boolean sabeEstado;

    private String nombre;
    
    @JsonIgnore
    @OneToMany(mappedBy = "categoria", cascade = CascadeType.ALL)
    private List<Subcategoria> subcategorias = new ArrayList<>();

    protected Categoria() {}

    public Categoria(String nombre, boolean sabeEstado){
        this.nombre = nombre;
        this.sabeEstado = sabeEstado;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean sabeEstado(){
        return this.sabeEstado;
    }

    public List<Subcategoria> getSubcategorias() {
        return subcategorias;
    }

    public void agregarSubcategoria(Subcategoria subcategoria) {
        this.subcategorias.add(subcategoria);
    }

    public Long getId() { return id; }
}
