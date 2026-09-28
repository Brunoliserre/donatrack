package ar.edu.utn.frba.dds.logistica.config;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

  private final CamionRepository camionRepository;

  public DataSeeder(CamionRepository camionRepository) {
    this.camionRepository = camionRepository;
  }

  @Override
  public void run(String... args) {
    if (camionRepository.count() > 0) return; // no seedear si ya hay datos

    Camion cam1 = new Camion();
    cam1.setPatente("AB 123 CD");
    cam1.setCapacidadVolumen(2000.0);
    cam1.setAltura(2.5);
    cam1.setCapacidadCarga(3500.0);

    DispositivoGPS gps1 = new DispositivoGPS();
    gps1.setIdentificador("GPS-001");
    gps1.setActivo(true);
    gps1.setFrecuenciaReporteSegundos(30);
    cam1.setDispositivoGPS(gps1);

    Camion cam2 = new Camion();
    cam2.setPatente("EF 456 GH");
    cam2.setCapacidadVolumen(3500.0);
    cam2.setAltura(3.0);
    cam2.setCapacidadCarga(5000.0);

    camionRepository.save(cam1);
    camionRepository.save(cam2);

    System.out.println("[Seed] Cargados " + camionRepository.count() + " camiones de prueba");
  }
}