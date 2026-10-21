package ar.edu.utn.frba.dds.web;

import ar.edu.utn.frba.dds.web.clients.ApiClientFactory;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import static org.assertj.core.api.Assertions.assertThat;

class TokenPropagationTest {
    @Test
    void obtainsTokenForEachServerSideRequest() {
        try (var api = new ApiFixture()) {
            var token = new java.util.concurrent.atomic.AtomicReference<>("first-access-token");
            var factory = new ApiClientFactory(RestClient.builder(), () -> Optional.of(token.get()),
                    Duration.ofSeconds(1), Duration.ofSeconds(1));
            var client = factory.create(api.url());
            client.get().uri("/camiones").retrieve().toBodilessEntity();
            token.set("renewed-access-token");
            client.get().uri("/camiones").retrieve().toBodilessEntity();
            assertThat(api.requests).extracting(ApiFixture.Request::authorization)
                    .containsExactly("Bearer first-access-token", "Bearer renewed-access-token");
        }
    }
}
