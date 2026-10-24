package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@Document(collection = "rutas")
public class RutaReparto {

    private static final java.util.Set<EstadoEntrega> RESUELTAS =
            java.util.EnumSet.of(EstadoEntrega.ENTREGADA, EstadoEntrega.NO_RECIBIDA, EstadoEntrega.NO_SATISFACTORIA);

    @Id
    private String id;
    private LocalDate fechaOperativa;
    private String camionId;
    private String identificadorChofer;
    private EstadoRuta estado;
    private List<DestinoRuta> destinos = new ArrayList<>();
    private LocalDateTime fechaHoraInicio;
    private LocalDateTime fechaHoraFin;
    private SeguimientoRuta seguimientoRuta;

    public void iniciarPorChofer(String identificadorChofer) {
        this.identificadorChofer = identificadorChofer;
        this.fechaHoraInicio = LocalDateTime.now();
        this.estado = EstadoRuta.INICIADA;
    }

    /**
     * La ruta en curso termina cuando la última de sus entregas queda resuelta: la entidad confirmó la recepción o
     * informó un problema. Nadie la cierra a mano; se deriva de lo que confirman las entidades.
     */
    public boolean finalizarSiCorresponde() {
        List<Entrega> entregas = obtenerEntregas();
        if (estado != EstadoRuta.INICIADA || entregas.isEmpty()
                || !entregas.stream().allMatch(e -> RESUELTAS.contains(e.getEstado()))) {
            return false;
        }
        this.estado = EstadoRuta.FINALIZADA;
        this.fechaHoraFin = LocalDateTime.now();
        return true;
    }

    public LocalDateTime getFechaHoraFin() {
        return fechaHoraFin;
    }

    /**
     * Copia de esta ruta recortada a las entregas que cumplen el filtro: los destinos que quedan sin entregas se
     * descartan y el original no se modifica (se usa para mostrarle a cada persona solo lo suyo).
     */
    public RutaReparto soloEntregas(Predicate<Entrega> visible) {
        RutaReparto copia = new RutaReparto();
        copia.id = id;
        copia.fechaOperativa = fechaOperativa;
        copia.camionId = camionId;
        copia.identificadorChofer = identificadorChofer;
        copia.estado = estado;
        copia.fechaHoraInicio = fechaHoraInicio;
        copia.fechaHoraFin = fechaHoraFin;
        copia.seguimientoRuta = seguimientoRuta;
        for (DestinoRuta destino : destinos) {
            DestinoRuta recortado = destino.soloEntregas(visible);
            if (!recortado.getEntregas().isEmpty()) copia.destinos.add(recortado);
        }
        return copia;
    }

    public List<Entrega> obtenerEntregas() {
        List<Entrega> resultado = new ArrayList<>();

        for (DestinoRuta destino : destinos) {
            resultado.addAll(destino.getEntregas());
        }

        return resultado;
    }

    public Optional<Entrega> buscarEntrega(String entregaId) {
        return obtenerEntregas().stream()
            .filter(entrega -> entrega.getId() != null && entrega.getId().equals(entregaId))
            .findFirst();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public LocalDate getFechaOperativa() {
        return fechaOperativa;
    }

    public void setFechaOperativa(LocalDate fechaOperativa) {
        this.fechaOperativa = fechaOperativa;
    }

    public String getCamionId() {
        return camionId;
    }

    public void setCamionId(String camionId) {
        this.camionId = camionId;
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

    @JsonIgnore
    public SeguimientoRuta getSeguimientoRuta() {
        return seguimientoRuta;
    }

    public void setSeguimientoRuta(SeguimientoRuta seguimientoRuta) {
        this.seguimientoRuta = seguimientoRuta;
    }
}
