package ar.edu.utn.frba.dds.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class IncentivosDtos {
    private IncentivosDtos() { }

    /** El impacto de un donante; {@code actividadesMensuales} viene ordenada del mes más viejo al más nuevo. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Metricas(String nombreUsuario, String categoriaActual, int totalDonacionesHistorico,
                           int donacionesExitosas, int totalBienesDonados, int totalOrganizacionesAyudadas,
                           int posicionRankingActivos, List<Actividad> actividadesMensuales) {
        public Metricas {
            actividadesMensuales = actividadesMensuales == null ? List.of() : List.copyOf(actividadesMensuales);
        }
    }

    /** Un mes de actividad; {@code periodo} en formato yyyy-MM. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Actividad(String periodo, int cantidadDonaciones, int misionesCumplidas) { }

    /** Una misión con su estado (COMPLETADA, EN_CURSO o BLOQUEADA), su progreso y cuánto falta. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MisionEstado(int orden, String nombre, String tipo, String categoriaDonante, String estado,
                               int progreso, int objetivo, int meta, int distanciaRestante,
                               LocalDate fechaCumplimiento, String insignia, String descripcion) {
        public boolean completada() { return "COMPLETADA".equals(estado); }
        public boolean enCurso() { return "EN_CURSO".equals(estado); }
        public boolean bloqueada() { return !completada() && !enCurso(); }
        /** Qué se cuenta en esta misión, para leer el progreso ("2 de 3 meses seguidos"). */
        public String unidad() {
            if (tipo == null) return "";
            return switch (tipo) {
                case "RACHA" -> "meses seguidos con donaciones";
                case "COMPLETITUD" -> "categorías distintas";
                case "HABIL_DONADOR" -> "bienes en una sola donación";
                case "DONACIONES_EXITOSAS" -> "donaciones recibidas por una entidad";
                default -> "";
            };
        }

        /** Porcentaje de avance hacia la meta, de 0 a 100. */
        public int porcentaje() {
            if (completada()) return 100;
            return meta <= 0 ? 0 : Math.min(100, Math.max(0, progreso * 100 / meta));
        }
    }

    /** {@code insigniaId} es el de la insignia del catálogo: el que se usa para mostrarla u ocultarla. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Insignia(Long insigniaId, String nombre, String textoDescriptivo, LocalDate fechaObtencion,
                           boolean visibleEnPerfil, LocalDate fechaPublicacion, String textoPublicacion,
                           String imagenUrl) { }

    /** El podio del último mes cerrado; {@code periodo} es null si todavía no se cerró ninguno. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Destacados(String periodo, List<Destacado> destacados) {
        public Destacados {
            destacados = destacados == null ? List.of() : List.copyOf(destacados);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Destacado(int posicion, String nombreUsuario, String categoria, int misionesCumplidas,
                            List<String> insigniasVisibles) {
        public Destacado {
            insigniasVisibles = insigniasVisibles == null ? List.of() : List.copyOf(insigniasVisibles);
        }
    }

    /** La evolución general del sistema (solo administración). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MetricasGlobales(int totalDonaciones, int totalDonantes, Map<String, Long> donantesPorCategoria,
                                   List<PeriodoGlobal> evolucionMensual) {
        public MetricasGlobales {
            donantesPorCategoria = donantesPorCategoria == null ? Map.of() : Map.copyOf(donantesPorCategoria);
            evolucionMensual = evolucionMensual == null ? List.of() : List.copyOf(evolucionMensual);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PeriodoGlobal(String periodo, int donaciones, int misionesCumplidas) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class RankingMensual {
        private final String periodo; private final boolean cerrado; private final List<EntradaRanking> entradas;
        @java.beans.ConstructorProperties({"periodo", "cerrado", "entradas"}) @JsonCreator
        public RankingMensual(String periodo, boolean cerrado, List<EntradaRanking> entradas) {
            this.periodo = periodo; this.cerrado = cerrado; this.entradas = entradas == null ? List.of() : entradas;
        }
        public String periodo() { return periodo; } public boolean cerrado() { return cerrado; }
        public List<EntradaRanking> entradas() { return entradas; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class EntradaRanking {
        private final int posicion; private final Long donanteId; private final int misionesCumplidas; private final int donaciones;
        @java.beans.ConstructorProperties({"posicion", "donanteId", "misionesCumplidas", "donaciones"}) @JsonCreator
        public EntradaRanking(int posicion, Long donanteId, int misionesCumplidas, int donaciones) {
            this.posicion = posicion; this.donanteId = donanteId; this.misionesCumplidas = misionesCumplidas; this.donaciones = donaciones;
        }
        public int posicion() { return posicion; } public Long donanteId() { return donanteId; }
        public int misionesCumplidas() { return misionesCumplidas; } public int donaciones() { return donaciones; }
    }
}
