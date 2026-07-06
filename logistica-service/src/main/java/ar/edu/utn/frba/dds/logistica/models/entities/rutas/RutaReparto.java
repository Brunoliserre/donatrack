package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RutaReparto {

    private Long id;
    private LocalDate fechaOperativa;
    private Camion camion;
    private String identificadorChofer;
    private EstadoRuta estado;
    private List<DestinoRuta> destinos = new ArrayList<>();
    private LocalDateTime fechaHoraInicio;
    private SeguimientoRuta seguimientoRuta;

    public void iniciarPorChofer(String identificadorChofer) {
        this.identificadorChofer = identificadorChofer;
        this.fechaHoraInicio = LocalDateTime.now();
        this.estado = EstadoRuta.INICIADA;
    }

    public List<Entrega> obtenerEntregas() {
        List<Entrega> resultado = new ArrayList<>();

        for (DestinoRuta destino : destinos) {
            resultado.addAll(destino.getEntregas());
        }

        return resultado;
    }

    public Optional<Entrega> buscarEntrega(Long entregaId) {
        return obtenerEntregas().stream()
                .filter(entrega -> entrega.getId() != null && entrega.getId().equals(entregaId))
                .findFirst();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getFechaOperativa() {
        return fechaOperativa;
    }

    public void setFechaOperativa(LocalDate fechaOperativa) {
        this.fechaOperativa = fechaOperativa;
    }

    public Camion getCamion() {
        return camion;
    }

    public void setCamion(Camion camion) {
        this.camion = camion;
    }

    public String getIdentificadorChofer() {
        return identificadorChofer;
    }

    public EstadoRuta getEstado() {
        return estado;
    }

    public void setEstado(EstadoRuta estado) {
        this.estado = estado;
    }

    public List<DestinoRuta> getDestinos() {
        return destinos;
    }

    public void agregarDestino(DestinoRuta destino) {
        this.destinos.add(destino);
    }

    public LocalDateTime getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    public SeguimientoRuta getSeguimientoRuta() {
        return seguimientoRuta;
    }

    public void setSeguimientoRuta(SeguimientoRuta seguimientoRuta) {
        this.seguimientoRuta = seguimientoRuta;
    }
}
