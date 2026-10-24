package ar.edu.utn.frba.dds.donaciones.config;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.services.EntidadBeneficiariaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Las entidades registradas antes de la geocodificación no tienen ubicación. Al arrancar se intenta ubicarlas, en
 * segundo plano para no demorar el inicio (cada consulta a Georef puede tardar hasta unos segundos). Las que no se
 * encuentran quedan sin ubicación y se reintentan en el próximo arranque o al editar su dirección.
 */
@Component
public class UbicacionEntidades implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(UbicacionEntidades.class);

    private final EntidadBeneficiariaRepository entidades;
    private final EntidadBeneficiariaService servicio;

    public UbicacionEntidades(EntidadBeneficiariaRepository entidades, EntidadBeneficiariaService servicio) {
        this.entidades = entidades;
        this.servicio = servicio;
    }

    @Override
    public void run(ApplicationArguments args) {
        Thread hilo = new Thread(this::ubicarPendientes, "ubicacion-entidades");
        hilo.setDaemon(true);
        hilo.start();
    }

    void ubicarPendientes() {
        int ubicadas = 0;
        int pendientes = 0;
        for (EntidadBeneficiaria entidad : entidades.findAll()) {
            if (entidad.tieneUbicacion() || entidad.getDireccion() == null || entidad.getDireccion().isBlank()) continue;
            pendientes++;
            if (servicio.ubicar(entidad)) {
                entidades.save(entidad);
                ubicadas++;
            }
        }
        if (pendientes > 0) {
            log.info("Ubicación de entidades: {} de {} sin ubicación se pudieron geocodificar", ubicadas, pendientes);
        }
    }
}
