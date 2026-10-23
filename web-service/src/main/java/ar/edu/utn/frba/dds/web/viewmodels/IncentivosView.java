package ar.edu.utn.frba.dds.web.viewmodels;

import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.MisionEstado;
import java.util.List;
import java.util.Map;

/**
 * Lo que muestra la página de incentivos del donante, ya calculado: los pasos de categoría, el gráfico de los
 * últimos meses, la comparación con el mes anterior y las misiones agrupadas por categoría (en orden).
 */
public record IncentivosView(List<PasoCategoria> categorias, List<BarraMes> grafico, Comparacion comparacion,
                             Map<String, List<MisionEstado>> misionesPorCategoria) {

    /** {@code estado}: done (superada), pending (la actual) o future (todavía no). */
    public record PasoCategoria(String nombre, String estado, int numero, boolean lineaPreviaCumplida) {
        public boolean superada() { return "done".equals(estado); }
    }

    /** Una barra del gráfico; {@code altura} es el porcentaje respecto del mes con más donaciones. */
    public record BarraMes(String periodo, String etiqueta, int donaciones, int misiones, int altura) { }

    public record Comparacion(String mesActual, int actual, String mesAnterior, int anterior) {
        public int diferencia() { return actual - anterior; }
    }
}
