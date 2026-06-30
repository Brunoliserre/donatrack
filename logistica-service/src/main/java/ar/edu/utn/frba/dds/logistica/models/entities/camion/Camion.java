package ar.edu.utn.frba.dds.logistica.models.entities.camion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Camion {

  private String patente;
  private Integer capacidadVolumen;
  private Integer altura;
  private Integer capacidadCarga;
  private Ubicacion puntoPartida;
  private Chofer chofer;
  private EstadoCamion estado;
  private List<Ubicacion> listadoUbicaciones;

  public Camion(String patente,
                Integer capacidadVolumen,
                Integer altura,
                Integer capacidadCarga,
                Ubicacion puntoPartida,
                Chofer chofer,
                EstadoCamion estado) {

    this.patente = patente;
    this.capacidadVolumen = capacidadVolumen;
    this.altura = altura;
    this.capacidadCarga = capacidadCarga;
    this.puntoPartida = puntoPartida;
    this.chofer = chofer;
    this.estado = estado;
    this.listadoUbicaciones = new ArrayList<>();
    this.listadoUbicaciones.add(puntoPartida);
  }

  public void transportar(Bien bien) {
  }

  public void cambiarDisponibilidad() {
  }

  public void asignarRuta(Ruta ruta) {
  }

  public Ubicacion getUltimaUbicacion() {
  }

  public Ubicacion getUbicacion(LocalDateTime fechaHora) {
  }

  // Getters y Setters

  public String getPatente() {
    return patente;
  }

  public void setPatente(String patente) {
    this.patente = patente;
  }

  public Integer getCapacidadVolumen() {
    return capacidadVolumen;
  }

  public void setCapacidadVolumen(Integer capacidadVolumen) {
    this.capacidadVolumen = capacidadVolumen;
  }

  public Integer getAltura() {
    return altura;
  }

  public void setAltura(Integer altura) {
    this.altura = altura;
  }

  public Integer getCapacidadCarga() {
    return capacidadCarga;
  }

  public void setCapacidadCarga(Integer capacidadCarga) {
    this.capacidadCarga = capacidadCarga;
  }

  public Ubicacion getPuntoPartida() {
    return puntoPartida;
  }

  public void setPuntoPartida(Ubicacion puntoPartida) {
    this.puntoPartida = puntoPartida;
  }

  public Chofer getChofer() {
    return chofer;
  }

  public void setChofer(Chofer chofer) {
    this.chofer = chofer;
  }

  public EstadoCamion getEstado() {
    return estado;
  }

  public void setEstado(EstadoCamion estado) {
    this.estado = estado;
  }

  public List<Ubicacion> getListadoUbicaciones() {
    return listadoUbicaciones;
  }

  public void setListadoUbicaciones(List<Ubicacion> listadoUbicaciones) {
    this.listadoUbicaciones = listadoUbicaciones;
  }
}
