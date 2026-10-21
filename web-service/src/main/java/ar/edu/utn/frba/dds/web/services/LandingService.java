package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donacion;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

@Service
public class LandingService {
    private final DonacionesClient donaciones;
    private final LogisticaClient logistica;
    // Mientras no existan endpoints públicos acotados, los backends exigen token y la landing es anónima.
    private final boolean datosEnVivo;

    public LandingService(DonacionesClient donaciones, LogisticaClient logistica,
            @Value("${web.landing.datos-en-vivo:false}") boolean datosEnVivo) {
        this.donaciones = donaciones;
        this.logistica = logistica;
        this.datosEnVivo = datosEnVivo;
    }

    public void populate(Model model) {
        model.addAttribute("datosEnVivo", datosEnVivo);
        if (!datosEnVivo) {
            // Sin llamadas a las APIs: la plantilla muestra "Disponible próximamente" en vez de números inventados.
            model.addAttribute("recientes", List.of());
            model.addAttribute("fechasIncompletas", false);
            return;
        }
        List<Donacion> delivered = PageData.load(model, "entregadas",
                () -> donaciones.donaciones(null, "ENTREGADA", null).stream()
                        .filter(d -> d.estado() != null && "ENTREGADA".equals(d.estado().tipo())).toList(), List.of());
        boolean available = !model.containsAttribute("entregadasError");
        model.addAttribute("totalEntregadas", available ? delivered.size() : null);
        model.addAttribute("totalBienes", available && delivered.stream().allMatch(d -> d.cantidad() != null)
                ? delivered.stream().mapToLong(Donacion::cantidad).sum() : null);
        // No inferir fechas de entrega a partir de fechaDeAsignacion.
        model.addAttribute("recientes", delivered.stream().filter(d -> deliveryDate(d) != null)
                .filter(d -> !deliveryDate(d).isBefore(LocalDate.now().minusMonths(1))
                        && !deliveryDate(d).isAfter(LocalDate.now()))
                .sorted(Comparator.comparing(LandingService::deliveryDate).reversed()).limit(4)
                .map(d -> new RecentDonation(d.primerBien() == null ? "Donación #" + d.id() : d.primerBien().descripcion(),
                        d.subcategoria() != null && d.subcategoria().categoria() != null
                                ? d.subcategoria().categoria().nombre() : "Donación",
                        d.entidadBeneficiariaDestino(), deliveryDate(d))).toList());
        model.addAttribute("fechasIncompletas", delivered.stream().anyMatch(d -> deliveryDate(d) == null));
        // Solo IDs explícitos: no contar entidades por nombre, ya que no es un identificador único.
        Long entidades = PageData.load(model, "entidadesConEntrega", () -> logistica.rutas().stream()
                .flatMap(r -> r.destinos().stream()).flatMap(d -> d.entregas().stream())
                .filter(e -> "ENTREGADA".equals(e.estado())).map(e -> e.entidadBeneficiariaId())
                .filter(Objects::nonNull).distinct().count(), null);
        model.addAttribute("totalEntidades", entidades);
        // Solo el total: el padrón de donors no se expone en la landing.
        PageData.load(model, "totalDonantes", () -> Integer.valueOf(donaciones.donantes().size()), null);
    }

    private static LocalDate deliveryDate(Donacion donacion) {
        return donacion.historialEstados().stream().filter(c -> "ENTREGADA".equals(c.estadoNuevo()))
                .map(c -> c.fecha()).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
    }

    public static final class RecentDonation {
        private final String descripcion;
        private final String categoria;
        private final String destino;
        private final LocalDate fecha;

        public RecentDonation(String descripcion, String categoria, String destino, LocalDate fecha) {
            this.descripcion = descripcion;
            this.categoria = categoria;
            this.destino = destino;
            this.fecha = fecha;
        }

        public String descripcion() { return descripcion; }
        public String categoria() { return categoria; }
        public String destino() { return destino; }
        public LocalDate fecha() { return fecha; }
    }
}
