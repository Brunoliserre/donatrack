package ar.edu.utn.frba.dds.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.util.List;

public final class IncentivosDtos {
    private IncentivosDtos() { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Metricas { private final String categoriaActual; private final int totalDonacionesHistorico; private final int totalOrganizacionesAyudadas; private final int posicionRankingActivos; @java.beans.ConstructorProperties({"categoriaActual", "totalDonacionesHistorico", "totalOrganizacionesAyudadas", "posicionRankingActivos"}) @JsonCreator public Metricas(String categoriaActual, int totalDonacionesHistorico, int totalOrganizacionesAyudadas, int posicionRankingActivos) { this.categoriaActual = categoriaActual; this.totalDonacionesHistorico = totalDonacionesHistorico; this.totalOrganizacionesAyudadas = totalOrganizacionesAyudadas; this.posicionRankingActivos = posicionRankingActivos; } public String categoriaActual() { return categoriaActual; } public int totalDonacionesHistorico() { return totalDonacionesHistorico; } public int totalOrganizacionesAyudadas() { return totalOrganizacionesAyudadas; } public int posicionRankingActivos() { return posicionRankingActivos; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Mision { private final String nombre; private final String categoriaDonante; private final int objetivo; private final LocalDate fechaCumplimiento; private final String insigniaOtorgada; @java.beans.ConstructorProperties({"nombre", "categoriaDonante", "objetivo", "fechaCumplimiento", "insigniaOtorgada"}) @JsonCreator public Mision(String nombre, String categoriaDonante, int objetivo, LocalDate fechaCumplimiento, String insigniaOtorgada) { this.nombre = nombre; this.categoriaDonante = categoriaDonante; this.objetivo = objetivo; this.fechaCumplimiento = fechaCumplimiento; this.insigniaOtorgada = insigniaOtorgada; } public String nombre() { return nombre; } public String categoriaDonante() { return categoriaDonante; } public int objetivo() { return objetivo; } public LocalDate fechaCumplimiento() { return fechaCumplimiento; } public String insigniaOtorgada() { return insigniaOtorgada; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Insignia { private final String nombre; private final String textoDescriptivo; private final LocalDate fechaObtencion; private final boolean visibleEnPerfil; @java.beans.ConstructorProperties({"nombre", "textoDescriptivo", "fechaObtencion", "visibleEnPerfil"}) @JsonCreator public Insignia(String nombre, String textoDescriptivo, LocalDate fechaObtencion, boolean visibleEnPerfil) { this.nombre = nombre; this.textoDescriptivo = textoDescriptivo; this.fechaObtencion = fechaObtencion; this.visibleEnPerfil = visibleEnPerfil; } public String nombre() { return nombre; } public String textoDescriptivo() { return textoDescriptivo; } public LocalDate fechaObtencion() { return fechaObtencion; } public boolean visibleEnPerfil() { return visibleEnPerfil; } }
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
