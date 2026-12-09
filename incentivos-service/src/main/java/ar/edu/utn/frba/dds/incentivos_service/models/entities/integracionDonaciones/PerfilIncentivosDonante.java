package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Entity
@Table(name = "Perfiles_Incentivos")
public class PerfilIncentivosDonante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "perfil_id")
    private Long id;

    // Referencia logica al Donante del donaciones-service (otro esquema/base). No hay
    // FK real entre servicios, se guarda el id nada mas para poder buscar el perfil.
    @Column(name = "donante_id", unique = true)
    private Long donanteId;

    @Column(name = "nombre_usuario")
    private String nombreUsuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria_actual")
    private CategoriaDonante categoriaActual;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_id")
    private List<ProgresoMision> progresos;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_id")
    private List<ResumenDonacion> historial;

    @Embedded
    private MetricasDonante metricas;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_id")
    private List<ActividadMensual> actividadesMensuales;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_id")
    private List<InsigniaObtenida> insigniasObtenidas;

    protected PerfilIncentivosDonante() {}

    public PerfilIncentivosDonante(Long donanteId, String nombreUsuario, List<ProgresoMision> progresos) {
        this.donanteId = donanteId;
        this.nombreUsuario = nombreUsuario;
        this.categoriaActual = CategoriaDonante.COLABORADOR;
        this.progresos = progresos;
        this.historial = new ArrayList<>();
        this.metricas = new MetricasDonante();
        this.actividadesMensuales = new ArrayList<>();
        this.insigniasObtenidas = new ArrayList<>();
    }

    /**
     * Suma una donación al perfil. Las donaciones se reproducen en orden de fecha y la misión en curso se evalúa con
     * el historial hasta esa donación, así que una misión queda cumplida en la fecha de la donación que la completó.
     * Si al completarse la siguiente ya está cumplida con el mismo historial, se completa también (en orden).
     * Una donación sin fecha (todavía en el depósito) cuenta para los totales, no para la actividad mensual.
     */
    public void actualizarConDonacion(ResumenDonacion resumen) {
        historial.add(resumen);

        metricas.actualizarConDonacion(resumen);
        LocalDate fecha = resumen.getFecha() != null ? resumen.getFecha() : LocalDate.now();
        if (resumen.getFecha() != null) {
            obtenerOCrearActividadMensual(fecha).registrarDonacion();
        }

        ProgresoMision actual = obtenerMisionActual();
        while (actual != null && actual.actualizar(historial, fecha)) {
            otorgarInsignia(actual, fecha);
            desbloquearSiguiente(actual);
            obtenerOCrearActividadMensual(fecha).registrarMisionCumplida();
            recalcularCategoria();
            actual = obtenerMisionActual();
        }
    }

    /** El progreso de la misión en curso visto hoy (una racha se corta si pasó un mes completo sin donar). */
    public void refrescarProgreso(YearMonth hoy) {
        ProgresoMision actual = obtenerMisionActual();
        if (actual != null) actual.refrescar(historial, hoy);
    }

    /**
     * Difunde las insignias obtenidas que todavía no se publicaron, una sola vez cada una. Si una publicación falla,
     * esa insignia queda pendiente y se reintenta la próxima vez.
     */
    public void publicarInsigniasPendientes(LocalDate hoy) {
        for (InsigniaObtenida obtenida : insigniasObtenidas) {
            if (!obtenida.pendienteDePublicar()) continue;
            try {
                obtenida.getInsignia().publicar(nombreUsuario);
                obtenida.marcarPublicada(hoy);
            } catch (RuntimeException fallo) {
                org.slf4j.LoggerFactory.getLogger(PerfilIncentivosDonante.class)
                        .warn("No se pudo difundir la insignia {}: {}",
                                obtenida.getInsignia() != null ? obtenida.getInsignia().getNombre() : "?",
                                fallo.getMessage());
            }
        }
    }

    /**
     * Lo que no se deduce de las donaciones se toma del perfil guardado antes: su id, la posición del último ranking
     * cerrado y, de cada insignia que ya tenía, si la eligió visible y si ya se difundió.
     */
    public void conservarDe(PerfilIncentivosDonante previo) {
        this.id = previo.id;
        this.metricas.actualizarPosicionRanking(previo.metricas.getPosicionRankingActivos());
        for (InsigniaObtenida obtenida : insigniasObtenidas) {
            previo.insigniasObtenidas.stream()
                    .filter(anterior -> mismaInsignia(anterior.getInsignia(), obtenida.getInsignia()))
                    .findFirst()
                    .ifPresent(obtenida::conservarDe);
        }
    }

    private static boolean mismaInsignia(Insignia a, Insignia b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getId() != null && b.getId() != null) return a.getId().equals(b.getId());
        return Objects.equals(a.getNombre(), b.getNombre());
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

    // La difusión no va acá: el perfil se recalcula seguido y publicaría de nuevo (ver publicarInsigniasPendientes).
    private void otorgarInsignia(ProgresoMision completada, LocalDate fecha) {
        Insignia insignia = completada.getMision().getInsigniaAsociada();
        if (insignia != null) {
            insigniasObtenidas.add(new InsigniaObtenida(insignia, fecha));
        }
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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDonanteId() { return donanteId; }
    public String getNombreUsuario() { return nombreUsuario; }
    public List<ResumenDonacion> getHistorial() { return historial; }
}