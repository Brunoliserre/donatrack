package bienes;
import categorias.Subcategoria;

public abstract class Bien{
  private String descripcion;
  private String foto;
  private Subcategoria subcategoria;
  private int cantidad;
  private UnidadDeBien unidadMedida;

  public Bien(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad) {
    this.descripcion = descripcion;
    this.foto = foto;
    this.subcategoria = subcategoria;
    this.cantidad = cantidad;
    this.unidadMedida = unidadMedida;
  }

  public String getDescripcion() {
        return descripcion;
    }

    public String getFoto() {
        return foto;
    }

    public Subcategoria getSubcategoria() {
        return subcategoria;
    }

  public Integer getCantidad(){
    return cantidad;
  }

  public UnidadDeBien getUnidadMedida(){
    return unidadMedida;
  }

}