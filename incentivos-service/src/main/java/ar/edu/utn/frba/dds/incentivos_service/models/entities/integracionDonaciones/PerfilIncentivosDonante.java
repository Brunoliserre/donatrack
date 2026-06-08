package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class PerfilIncentivosDonante {

    private String nombreUsuario;
    private CategoriaDonante categoriaActual;
    private List<ProgresoMision> progresos;
    private List<ResumenDonacion> historial;
    private MetricasDonante metricas;
    private List<ActividadMensual> actividadesMensuales;
    private List<InsigniaObtenida> insigniasObtenidas;

    public PerfilIncentivosDonante(String nombreUsuario, List<ProgresoMision> progresos) {
        this.nombreUsuario = nombreUsuario;
        this.categoriaActual = CategoriaDonante.COLABORADOR;
        this.progresos = progresos;
        this.historial = new ArrayList<>();
        this.metricas = new MetricasDonante();
        this.actividadesMensuales = new ArrayList<>();
        this.insigniasObtenidas = new ArrayList<>();
    }

    public void actualizarConDonacion(ResumenDonacion resumen) {
        historial.add(resumen);

        metricas.actualizarConDonacion(resumen);
        obtenerOCrearActividadMensual(resumen.getFecha()).registrarDonacion();

        ProgresoMision actual = obtenerMisionActual();
        if (actual == null) return; // todas las misiones completadas

        boolean recienCompletada = actual.actualizar(historial);

        if (recienCompletada) {
            otorgarInsignia(actual);
            desbloquearSiguiente(actual);
            obtenerOCrearActividadMensual(resumen.getFecha()).registrarMisionCumplida();
            recalcularCategoria();
        }
    }

    public ProgresoMision obtenerMisionActual() {
        return progresos.stream()
                .filter(p -> p.isDesbloqueada() && !p.isCompletada())
                .min(Comparator.comparingInt(p -> p.getMision().getOrdenSecuencial()))
                .orElse(null);
    }

    public void recalcularCategoria() {
        boolean todasCompletadas = progresos.stream()
                .filter(p -> p.getMision().getCategoriaDonante() == categoriaActual)
                .allMatch(ProgresoMision::isCompletada);

        if (todasCompletadas) {
            categoriaActual = categoriaActual.siguiente();
        }
    }

    private void otorgarInsignia(ProgresoMision completada) {
        Insignia insignia = completada.getMision().getInsigniaAsociada();
        InsigniaObtenida obtenida = new InsigniaObtenida(insignia);
        insigniasObtenidas.add(obtenida);
        insignia.publicar(nombreUsuario);
    }

    private void desbloquearSiguiente(ProgresoMision completada) {
        Mision siguiente = completada.getMision().getSiguiente();
        if (siguiente == null) return;

        progresos.stream()
                .filter(p -> p.getMision().equals(siguiente))
                .findFirst()
                .ifPresent(ProgresoMision::desbloquear);
    }

    private ActividadMensual obtenerOCrearActividadMensual(LocalDate fecha) {
        YearMonth periodo = YearMonth.from(fecha);
        return actividadesMensuales.stream()
                .filter(a -> YearMonth.from(a.getPeriodo()).equals(periodo))
                .findFirst()
                .orElseGet(() -> {
                    ActividadMensual nueva = new ActividadMensual(periodo.atDay(1));
                    actividadesMensuales.add(nueva);
                    return nueva;
                });
    }

    // Getters

    public MetricasDonante getMetricas() { return metricas; }

    public CategoriaDonante getCategoriaActual() { return categoriaActual; }

    public List<ActividadMensual> getActividadesMensuales() { return actividadesMensuales; }

    public List<ProgresoMision> getProgresos() { return progresos; }

    public List<InsigniaObtenida> getInsigniasObtenidas() { return insigniasObtenidas; }
}