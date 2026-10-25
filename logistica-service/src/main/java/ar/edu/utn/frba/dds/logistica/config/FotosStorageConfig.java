package ar.edu.utn.frba.dds.logistica.config;

import ar.edu.utn.frba.dds.logistica.storage.AlmacenFotos;
import ar.edu.utn.frba.dds.logistica.storage.MinioAlmacenFotos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FotosStorageConfig {
    @Bean
    AlmacenFotos almacenFotos(@Value("${fotos.storage.endpoint}") String endpoint,
                              @Value("${fotos.storage.access-key}") String accessKey,
                              @Value("${fotos.storage.secret-key}") String secretKey,
                              @Value("${fotos.storage.bucket}") String bucket) {
        return new MinioAlmacenFotos(endpoint, accessKey, secretKey, bucket);
    }
}
