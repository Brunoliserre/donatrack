package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;

import java.util.List;

public abstract class Mision {
    private String nombre;
    private int objetivo;              
    private int ordenSecuencial;
    private CategoriaDonante categoriaDonante;
    private Insignia insigniaAsociada;
    private Mision siguiente;

    public Mision(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente) {
        this.nombre = nombre;
        this.objetivo = objetivo;
        this.ordenSecuencial = ordenSecuencial;
        this.categoriaDonante = categoriaDonante;
        this.insigniaAsociada = insigniaAsociada;
        this.siguiente = siguiente;
    }

    public abstract int calcularProgreso(List<ResumenDonacion> resumenes);

    // Getters
    public String getNombre() { return nombre; }
    public int getObjetivo() { return objetivo; }
    public CategoriaDonante getCategoriaDonante() { return categoriaDonante; }
    public Insignia getInsigniaAsociada() { return insigniaAsociada; }
    public int getOrdenSecuencial() { return ordenSecuencial; }
    public Mision getSiguiente() { return siguiente; }

}