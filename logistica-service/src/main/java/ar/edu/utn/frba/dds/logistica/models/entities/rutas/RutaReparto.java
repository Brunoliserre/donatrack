package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RutaReparto {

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
}
