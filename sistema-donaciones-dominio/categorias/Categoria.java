package categorias;

public class Categoria {
    private boolean usable;

    public Categoria(boolean usable){
        this.usable = usable;
    }

    public boolean esUsable(){
        return this.usable;
    }
}
