package ar.edu.utn.frba.dds.donaciones.config;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Datos de demostración para que la landing y las pantallas tengan algo que mostrar.
 * <p>
 * Apagado por defecto: se enciende con {@code SEED_DEMO=true}. Solo carga si la base está vacía (sin
 * donaciones ni entidades), de modo que los ids de las entidades arrancan en 1, 2 y 3; el seeder de
 * logística usa esos mismos ids para sus entregas. Un fallo acá se registra pero nunca impide arrancar.
 */
@Component
@ConditionalOnProperty(name = "donatrack.seed.demo", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final DonacionRepository donaciones;
    private final DonanteRepository donantes;
    private final EntidadBeneficiariaRepository entidades;
    private final NecesidadRepository necesidades;
    private final PlatformTransactionManager transacciones;

    public DemoDataSeeder(DonacionRepository donaciones, DonanteRepository donantes,
                          EntidadBeneficiariaRepository entidades, NecesidadRepository necesidades,
                          PlatformTransactionManager transacciones) {
        this.donaciones = donaciones;
        this.donantes = donantes;
        this.entidades = entidades;
        this.necesidades = necesidades;
        this.transacciones = transacciones;
    }

    @Override
    public void run(String... args) {
        if (donaciones.count() > 0 || entidades.count() > 0) {
            log.info("[Seed demo] La base ya tiene datos: no se carga nada.");
            return;
        }
        try {
            // Una sola transacción: Bien y Necesidad cascadean PERSIST sobre la Subcategoria, que se reutiliza.
            new TransactionTemplate(transacciones).executeWithoutResult(status -> cargar());
            log.info("[Seed demo] Cargadas {} donaciones, {} donantes y {} entidades de demostración.",
                    donaciones.count(), donantes.count(), entidades.count());
        } catch (RuntimeException e) {
            log.warn("[Seed demo] No se pudieron cargar los datos de demostración: {}", e.toString());
        }
    }

    void cargar() {
        UnidadMedida unidad = new UnidadMedida("Unidad");
        Categoria mobiliario = new Categoria("Mobiliario", true);
        Categoria ropa = new Categoria("Ropa", true);
        Categoria electro = new Categoria("Electrodomésticos", true);
        Subcategoria sillas = new Subcategoria("Sillas", mobiliario, false);
        Subcategoria mesas = new Subcategoria("Mesas", mobiliario, false);
        Subcategoria abrigos = new Subcategoria("Abrigos", ropa, false);
        Subcategoria heladeras = new Subcategoria("Heladeras", electro, false);

        // Documentos 9000000X: no son DNI válidos, se distinguen a simple vista de datos reales.
        Donante ana = donantes.guardar(new Donante("Ana Martínez", 90000001L, TipoDocumento.DNI, TipoDonante.HUMANO));
        Donante luis = donantes.guardar(new Donante("Luis Fernández", 90000002L, TipoDocumento.DNI, TipoDonante.HUMANO));
        Donante marta = donantes.guardar(new Donante("Marta Gómez", 90000003L, TipoDocumento.DNI, TipoDonante.HUMANO));

        // El orden fija los ids 1, 2 y 3: logística los usa en sus entregas de demostración.
        EntidadBeneficiaria comedor = entidades.guardar(new EntidadBeneficiaria("Comedor Sol", "Av. Medrano 951, CABA"));
        EntidadBeneficiaria hogar = entidades.guardar(new EntidadBeneficiaria("Hogar Esperanza", "Mitre 1200, Avellaneda"));
        EntidadBeneficiaria biblioteca = entidades.guardar(
                new EntidadBeneficiaria("Biblioteca Popular Norte", "Libertador 4500, Vicente López"));

        Necesidad sillasComedor = necesidad(comedor, sillas, "Sillas para el comedor", 20);
        Necesidad mesasComedor = necesidad(comedor, mesas, "Mesas para el salón", 6);
        Necesidad abrigosHogar = necesidad(hogar, abrigos, "Abrigos para el invierno", 40);
        Necesidad heladeraHogar = necesidad(hogar, heladeras, "Heladera para la cocina", 1);
        Necesidad mesasBiblioteca = necesidad(biblioteca, mesas, "Mesas de estudio", 8);

        // Las cuatro primeras llegan a destino y alimentan la landing; ver DemoRutasSeeder en logística.
        entregada(ana, "Sillas de oficina", sillas, 12, unidad, sillasComedor);
        entregada(luis, "Mesas plegables", mesas, 4, unidad, mesasComedor);
        entregada(marta, "Camperas de abrigo", abrigos, 30, unidad, abrigosHogar);
        entregada(ana, "Heladera familiar", heladeras, 1, unidad, heladeraHogar);

        // Otros estados, para que las demás pantallas también muestren algo.
        donaciones.guardar(nueva(luis, "Sillas de comedor", sillas, 8, unidad));
        Donacion asignada = nueva(marta, "Mesas de estudio", mesas, 6, unidad);
        asignada.marcarAsignacionRealizada(new AsignacionDonacion(asignada, mesasBiblioteca, 0.8, LocalDate.now()));
        donaciones.guardar(asignada);
    }

    private Necesidad necesidad(EntidadBeneficiaria entidad, Subcategoria subcategoria, String descripcion, int cantidad) {
        Necesidad necesidad = new NecesidadExtraordinaria(subcategoria, descripcion, cantidad);
        necesidad.setEntidadBeneficiaria(entidad);
        return necesidades.guardar(necesidad);
    }

    private Donacion nueva(Donante donante, String descripcion, Subcategoria subcategoria, int cantidad, UnidadMedida unidad) {
        Donacion donacion = new Donacion(new ArrayList<>(List.of(
                new BienUsable(descripcion, null, subcategoria, cantidad, unidad, false))));
        donacion.setDonante(donante);
        return donacion;
    }

    private void entregada(Donante donante, String descripcion, Subcategoria subcategoria, int cantidad,
                           UnidadMedida unidad, Necesidad necesidad) {
        Donacion donacion = nueva(donante, descripcion, subcategoria, cantidad, unidad);
        donacion.marcarAsignacionRealizada(new AsignacionDonacion(donacion, necesidad, 1.0, LocalDate.now()));
        donacion.marcarListaParaEntregar();
        donacion.marcarEnTraslado();
        donacion.confirmarEntrega();
        donaciones.guardar(donacion);
    }
}
