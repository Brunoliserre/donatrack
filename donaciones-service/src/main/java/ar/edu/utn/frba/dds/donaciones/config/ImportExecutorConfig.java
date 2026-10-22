package ar.edu.utn.frba.dds.donaciones.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ImportExecutorConfig {

    @Bean(name = "importTaskExecutor", destroyMethod = "shutdownNow")
    public ExecutorService importTaskExecutor() {
        return Executors.newSingleThreadExecutor(
                Thread.ofVirtual().name("import-csv-", 0).factory());
    }
}
