package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.Metricas;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.MisionEstado;
import ar.edu.utn.frba.dds.web.viewmodels.IncentivosView;
import ar.edu.utn.frba.dds.web.viewmodels.IncentivosView.BarraMes;
import ar.edu.utn.frba.dds.web.viewmodels.IncentivosView.Comparacion;
import ar.edu.utn.frba.dds.web.viewmodels.IncentivosView.PasoCategoria;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;
import org.springframework.stereotype.Service;

/** Arma la vista de incentivos a partir de las métricas y misiones que publica el servicio de incentivos. */
@Service
public class PerfilIncentivosService {
    public static final List<String> CATEGORIAS = List.of("COLABORADOR", "SOSTENEDOR", "TRANSFORMADOR");
    static final int MESES_EN_GRAFICO = 6;
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("es-AR"));

    public IncentivosView vista(Metricas metricas, List<MisionEstado> misiones, YearMonth hoy) {
        List<BarraMes> grafico = metricas == null ? List.of()
                : barras(metricas.actividadesMensuales(), a -> a.periodo(), a -> a.cantidadDonaciones(),
                        a -> a.misionesCumplidas(), hoy);
        return new IncentivosView(categorias(metricas, misiones), grafico, comparacion(grafico),
                porCategoria(misiones));
    }

    /**
     * Los últimos {@value #MESES_EN_GRAFICO} meses hasta {@code hoy}, con los meses sin actividad en cero (el
     * servicio solo informa los meses en que hubo algo). Sirve también para la serie global del administrador.
     */
    public <T> List<BarraMes> barras(List<T> datos, java.util.function.Function<T, String> periodo,
                                     ToIntFunction<T> donaciones, ToIntFunction<T> misiones, YearMonth hoy) {
        Map<YearMonth, int[]> porMes = new LinkedHashMap<>();
        for (T dato : datos) {
            YearMonth mes = mes(periodo.apply(dato));
            if (mes == null) continue;
            int[] valores = porMes.computeIfAbsent(mes, m -> new int[2]);
            valores[0] += donaciones.applyAsInt(dato);
            valores[1] += misiones.applyAsInt(dato);
        }
        List<BarraMes> barras = new ArrayList<>();
        int maximo = 0;
        for (int i = MESES_EN_GRAFICO - 1; i >= 0; i--) {
            maximo = Math.max(maximo, porMes.getOrDefault(hoy.minusMonths(i), new int[2])[0]);
        }
        for (int i = MESES_EN_GRAFICO - 1; i >= 0; i--) {
            YearMonth mes = hoy.minusMonths(i);
            int[] valores = porMes.getOrDefault(mes, new int[2]);
            int altura = maximo == 0 ? 0 : Math.max(valores[0] > 0 ? 4 : 0, valores[0] * 100 / maximo);
            barras.add(new BarraMes(mes.toString(), etiqueta(mes), valores[0], valores[1], altura));
        }
        return barras;
    }

    public static String etiqueta(YearMonth mes) {
        return MES.format(mes).replace(".", "");
    }

    private static YearMonth mes(String periodo) {
        try {
            return periodo == null ? null : YearMonth.parse(periodo.length() > 7 ? periodo.substring(0, 7) : periodo);
        } catch (DateTimeParseException invalido) {
            return null;
        }
    }

    private static Comparacion comparacion(List<BarraMes> grafico) {
        if (grafico.size() < 2) return null;
        BarraMes actual = grafico.get(grafico.size() - 1);
        BarraMes anterior = grafico.get(grafico.size() - 2);
        return new Comparacion(actual.etiqueta(), actual.donaciones(), anterior.etiqueta(), anterior.donaciones());
    }

    /**
     * Las categorías anteriores a la actual están superadas; la actual también si ya cumplió todas las misiones
     * (no hay categoría por encima de Transformador).
     */
    private static List<PasoCategoria> categorias(Metricas metricas, List<MisionEstado> misiones) {
        int actual = metricas == null ? -1 : CATEGORIAS.indexOf(metricas.categoriaActual());
        boolean todasCumplidas = !misiones.isEmpty() && misiones.stream().allMatch(MisionEstado::completada);
        List<PasoCategoria> pasos = new ArrayList<>();
        for (int i = 0; i < CATEGORIAS.size(); i++) {
            String estado = i < actual || (i == actual && todasCumplidas) ? "done" : i == actual ? "pending" : "future";
            boolean lineaPrevia = i > 0 && i <= actual;
            pasos.add(new PasoCategoria(CATEGORIAS.get(i), estado, i + 1, lineaPrevia));
        }
        return pasos;
    }

    private static Map<String, List<MisionEstado>> porCategoria(List<MisionEstado> misiones) {
        Map<String, List<MisionEstado>> grupos = new LinkedHashMap<>();
        CATEGORIAS.forEach(categoria -> grupos.put(categoria, new ArrayList<>()));
        for (MisionEstado mision : misiones) {
            grupos.computeIfAbsent(mision.categoriaDonante() == null ? "OTRAS" : mision.categoriaDonante(),
                    c -> new ArrayList<>()).add(mision);
        }
        grupos.values().forEach(lista -> lista.sort(java.util.Comparator.comparingInt(MisionEstado::orden)));
        grupos.values().removeIf(List::isEmpty);
        return grupos;
    }
}
