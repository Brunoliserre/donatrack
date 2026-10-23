package ar.edu.utn.frba.dds.web.viewmodels;

import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.UbicacionCamion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Un camión para el mapa de seguimiento. Un camión físico está en un solo lugar aunque lleve varias rutas, así
 * que se agrupa por su id: {@code rutaIds} son todas las rutas activas de la persona que lo usan y la posición es
 * la más reciente entre ellas. Sin latitud ni longitud si todavía no reportó su posición; con {@code error} si no
 * se pudo consultar. Es un record porque también se serializa tal cual al navegador.
 * <p>
 * {@code entregasPropias} y {@code entregasCompletadas} cuentan todas las entregas de la persona que viajan con
 * ese camión (las que la página lista), no las de los demás: el avance de la ruta entera no es lo que la persona
 * espera ver y revela datos ajenos. {@code camionId} es el id interno y no sale al navegador.
 */
public record CamionView(List<String> rutaIds, @JsonIgnore String camionId, String patente, Double latitud,
                         Double longitud, Double velocidadKmH, LocalDateTime fechaHora, int entregasPropias,
                         int entregasCompletadas, String error) {

    public CamionView {
        rutaIds = rutaIds == null ? List.of() : List.copyOf(rutaIds);
    }

    public static CamionView de(String rutaId, String camionId, UbicacionCamion camion) {
        var ubicacion = camion == null ? null : camion.ubicacion();
        return new CamionView(List.of(rutaId), camionId, camion == null ? null : camion.patenteCamion(),
                ubicacion == null ? null : ubicacion.latitud(), ubicacion == null ? null : ubicacion.longitud(),
                ubicacion == null ? null : ubicacion.velocidadKmH(), ubicacion == null ? null : ubicacion.fechaHora(),
                0, 0, null);
    }

    public static CamionView conError(String rutaId, String camionId, String mensaje) {
        return new CamionView(List.of(rutaId), camionId, null, null, null, null, null, 0, 0, mensaje);
    }

    /** Hay una posición que dibujar en el mapa. */
    public boolean ubicado() {
        return latitud != null && longitud != null;
    }

    /** Para identificar el marcador: la patente, o la ruta si todavía no se sabe de qué camión se trata. */
    public String clave() {
        return patente != null ? patente : (rutaIds.isEmpty() ? "" : rutaIds.get(0));
    }

    public CamionView conCuentas(int propias, int completadas) {
        return new CamionView(rutaIds, camionId, patente, latitud, longitud, velocidadKmH, fechaHora, propias,
                completadas, error);
    }

    /**
     * Une dos vistas del mismo camión: las rutas se suman y manda la posición más reciente. Si una falló y la otra
     * no, vale la que funcionó; el error solo queda si fallaron las dos. Las cuentas se calculan aparte.
     */
    public CamionView unidoCon(CamionView otro) {
        CamionView base = error != null && otro.error == null ? otro
                : otro.error != null && error == null ? this : masReciente(this, otro);
        List<String> rutas = new ArrayList<>(rutaIds);
        otro.rutaIds.stream().filter(r -> !rutas.contains(r)).forEach(rutas::add);
        return new CamionView(rutas, base.camionId, base.patente, base.latitud, base.longitud, base.velocidadKmH,
                base.fechaHora, base.entregasPropias, base.entregasCompletadas, base.error);
    }

    private static CamionView masReciente(CamionView a, CamionView b) {
        if (!a.ubicado()) return b.ubicado() ? b : a;
        if (!b.ubicado()) return a;
        return Comparator.comparing(CamionView::fechaHora, Comparator.nullsFirst(Comparator.naturalOrder()))
                .compare(a, b) >= 0 ? a : b;
    }
}
