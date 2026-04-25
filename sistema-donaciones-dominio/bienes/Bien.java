package bienes;
import categorias.*;
import java.time.LocalDate;

public abstract class Bien{
  private String descripcion;
  private String foto;
  private Subcategoria subcategoria;
  private int cantidad;
  private UnidadDeBien unidad;

  public Bien(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad) {
    this.descripcion = descripcion;
    this.foto = foto;
    this.subcategoria = subcategoria;
    this.cantidad = cantidad;
    this.unidad = unidad;
  }

  //PERECEDERO
  public abstract LocalDate getFechaVencimiento();

  public abstract boolean esPerecedero();


  //USO
  public abstract boolean esUsable(); 

  public abstract Boolean esUsado();


  //GETTERS
  public Subcategoria getSubcategoria(){
    return this.subcategoria;
  }

  public UnidadDeBien getUnidad(){
    return unidad;
  }

  public Integer getCantidad(){
    return cantidad;
  }
}
