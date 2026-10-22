package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.services.AdministradorService;
import jakarta.persistence.EntityManagerFactory;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfSystemProperty(named = "perf", matches = "true")
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.format_sql=false",
        "spring.task.scheduling.enabled=false"
})
@DisplayName("Rendimiento de importacion CSV contra MySQL")
class ImportacionCsvPerformanceTest {

    @Autowired
    private AdministradorService administradorService;

    @Autowired
    private DonanteRepository donanteRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("mide tiempo, consultas e inserciones del archivo de referencia")
    void mideImportacionDelArchivoDeReferencia() throws Exception {
        String ruta = System.getProperty("donantes.csv");
        Assumptions.assumeTrue(ruta != null && !ruta.isBlank() && Files.exists(Path.of(ruta)),
                "Definir -Ddonantes.csv=<ruta> para ejecutar esta verificacion");

        Statistics estadisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        estadisticas.setStatisticsEnabled(true);
        estadisticas.clear();
        AtomicInteger notificaciones = new AtomicInteger();
        long inicio = System.nanoTime();

        var resumen = administradorService.importarDonantes(
                new FileInputStream(ruta), "donantes.csv", filas -> notificaciones.incrementAndGet());

        long duracionMs = (System.nanoTime() - inicio) / 1_000_000;
        long sentencias = estadisticas.getPrepareStatementCount();
        long consultas = estadisticas.getQueryExecutionCount();
        long cargas = estadisticas.getEntityLoadCount();
        long inserciones = estadisticas.getEntityInsertCount();
        long actualizaciones = estadisticas.getEntityUpdateCount();
        long total = donanteRepository.count();
        double filasPorSegundo = duracionMs == 0 ? 0 : resumen.procesados() * 1000.0 / duracionMs;

        System.out.printf(
                "PERF elapsedMs=%d rows=%d created=%d updated=%d skipped=%d rowsPerSec=%.1f "
                        + "notifications=%d donorsInDb=%d statements=%d queries=%d loads=%d "
                        + "inserts=%d updates=%d%n",
                duracionMs, resumen.procesados(), resumen.creados(), resumen.actualizados(),
                resumen.omitidos(), filasPorSegundo, notificaciones.get(), total,
                sentencias, consultas, cargas, inserciones, actualizaciones);

        int esperados = Integer.getInteger("perf.expected", 20000);
        assertEquals(esperados, resumen.procesados());
        assertEquals(0, resumen.omitidos());
        assertEquals(resumen.creados(), total);
        assertTrue(consultas <= 100,
                "la importacion deberia precargar emails por lote, no consultar una vez por fila");
    }
}
