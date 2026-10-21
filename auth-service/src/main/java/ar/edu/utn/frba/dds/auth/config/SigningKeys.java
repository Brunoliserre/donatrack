package ar.edu.utn.frba.dds.auth.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SigningKeys {
    @Bean
    RSAKey signingKey(@Value("${auth.signing-key-path}") Path path) throws Exception {
        // Clave privada persistente fuera del proyecto. Nunca se regenera por cada inicio.
        Files.createDirectories(path.toAbsolutePath().getParent());
        if (!Files.exists(path)) {
            RSAKey generated = new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
            try {
                Files.writeString(path, generated.toJSONString(), StandardOpenOption.CREATE_NEW);
                if (Files.getFileStore(path).supportsFileAttributeView("posix")) {
                    Files.setPosixFilePermissions(path, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
                }
            } catch (java.nio.file.FileAlreadyExistsException ignored) {
                // Otro inicio ganó la creación; usar la misma clave persistida.
            }
        }
        RSAKey key = RSAKey.parse(Files.readString(path));
        if (!key.isPrivate()) throw new IllegalStateException("Falta la clave privada de firma");
        return key;
    }
    @Bean
    JWKSource<SecurityContext> jwkSource(RSAKey key) {
        JWKSet set = new JWKSet(key);
        return (selector, context) -> selector.select(set);
    }
}
