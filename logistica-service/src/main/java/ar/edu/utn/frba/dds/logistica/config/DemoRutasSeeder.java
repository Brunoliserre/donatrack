package ar.edu.utn.frba.dds.logistica.config;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Entregas de demostración que acompañan a los datos de donaciones (ver DemoDataSeeder en ese servicio).
 * <p>
 * Apagado por defecto: se enciende con {@code SEED_DEMO=true}. Solo carga si no hay rutas. Las entregas
 * apuntan a las entidades 1 y 2 y a las donaciones 1 a 4, que son los ids que genera el seeder de donaciones
 * sobre una base vacía; con datos previos en donaciones esos ids pueden no coincidir.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@ConditionalOnProperty(name = "donatrack.seed.demo", havingValue = "true")
public class DemoRutasSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoRutasSeeder.class);

    private final RutaRepository rutas;
    private final CamionRepository camiones;

    public DemoRutasSeeder(RutaRepository rutas, CamionRepository camiones) {
        this.rutas = rutas;
        this.camiones = camiones;
    }

    @Override
    public void run(String... args) {
        if (rutas.count() > 0) {
            finalizarRutasYaResueltas();
            log.info("[Seed demo] Ya hay rutas: no se carga nada.");
            return;
        }
        try {
            rutas.save(rutaEntregada());
            log.info("[Seed demo] Cargada una ruta de demostración con 4 entregas confirmadas.");
        } catch (RuntimeException e) {
            log.warn("[Seed demo] No se pudo cargar la ruta de demostración: {}", e.toString());
        }
    }

    private void finalizarRutasYaResueltas() {
        try {
            rutas.findAll().stream()
                    .filter(RutaReparto::finalizarSiCorresponde)
                    .forEach(rutas::save);
        } catch (RuntimeException e) {
            log.warn("[Seed demo] No se pudieron revisar rutas iniciadas ya resueltas: {}", e.toString());
        }
    }

    RutaReparto rutaEntregada() {
        String camionId = camiones.findAll().stream().findFirst().map(Camion::getId).orElse("camion-demo");
        RutaReparto ruta = new RutaReparto();
        ruta.setFechaOperativa(LocalDate.now());
        ruta.setCamionId(camionId);
        ruta.setEstado(EstadoRuta.FINALIZADA);

        DestinoRuta comedor = new DestinoRuta();
        comedor.setOrden(1);
        comedor.agregarEntrega(entrega("demo-e1", "1", "1", "Comedor Sol", "Av. Medrano 951, CABA", camionId));
        comedor.agregarEntrega(entrega("demo-e2", "2", "1", "Comedor Sol", "Av. Medrano 951, CABA", camionId));
        ruta.agregarDestino(comedor);

        DestinoRuta hogar = new DestinoRuta();
        hogar.setOrden(2);
        hogar.agregarEntrega(entrega("demo-e3", "3", "2", "Hogar Esperanza", "Mitre 1200, Avellaneda", camionId));
        hogar.agregarEntrega(entrega("demo-e4", "4", "2", "Hogar Esperanza", "Mitre 1200, Avellaneda", camionId));
        ruta.agregarDestino(hogar);
        return ruta;
    }

    private Entrega entrega(String id, String donacionId, String entidadId, String entidad, String direccion,
                            String camionId) {
        Entrega entrega = new Entrega();
        entrega.setId(id);
        entrega.setCodigoEntrega(id.toUpperCase());
        entrega.setDonacionId(donacionId);
        entrega.setEntidadBeneficiariaId(entidadId);
        entrega.setEntidadBeneficiariaNombre(entidad);
        entrega.setDireccionDestino(direccion);
        entrega.setEstado(EstadoEntrega.ENTREGADA);
        entrega.setCamionResponsableId(camionId);
        entrega.setFechaProgramada(LocalDate.now());
        entrega.setFechaHoraEntrega(LocalDateTime.now());
        return entrega;
    }
}
