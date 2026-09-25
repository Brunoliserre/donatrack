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
@Table(name = "Perfiles_Incentivos_Donante")
public class PerfilIncentivosDonante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "perfil_incentivos_donante_id")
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
    @JoinColumn(name = "perfil_incentivos_donante_id")
    private List<ProgresoMision> progresos;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_incentivos_donante_id")
    private List<ResumenDonacion> historial;

    @Embedded
    private MetricasDonante metricas;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_incentivos_donante_id")
    private List<ActividadMensual> actividadesMensuales;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_incentivos_donante_id")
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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDonanteId() { return donanteId; }
}