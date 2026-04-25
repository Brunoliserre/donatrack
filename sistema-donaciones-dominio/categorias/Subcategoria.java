package categorias;

public class Subcategoria {
    private Categoria categoria;
    private boolean esPerecedera;

    public Subcategoria(Categoria categoria){
        this.categoria =categoria;
    }

    public boolean esUsable(){
        return categoria.esUsable();
    }

    public boolean esPerecedera(){
        return this.esPerecedera;
    }
}
