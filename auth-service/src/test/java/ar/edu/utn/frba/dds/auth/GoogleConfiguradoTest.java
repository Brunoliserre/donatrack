package ar.edu.utn.frba.dds.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Con credenciales de Google, el login ofrece Google a donantes y entidades y la pestaña viaja hasta la vuelta. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth-google-tests;DB_CLOSE_DELAY=-1",
        "auth.client-secret=test-only-client-secret-at-least-32-characters",
        "auth.service-client-secret=test-only-service-secret-at-least-32-characters",
        "auth.google.client-id=google-client-de-prueba", "auth.google.client-secret=google-secret-de-prueba",
        "auth.bootstrap.email=", "auth.bootstrap.password=", "auth.bootstrap.business-id=0"})
@AutoConfigureMockMvc
class GoogleConfiguradoTest {
    @Autowired MockMvc mvc;

    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) throws Exception {
        String key = Files.createTempDirectory("donatrack-auth-google").resolve("signing.jwk").toString();
        registry.add("auth.signing-key-path", () -> key);
    }

    @Test void theLoginOffersGoogleAndSendsTheChosenTabToGoogle() throws Exception {
        mvc.perform(get("/auth/login").param("role", "ENTIDAD")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Continuar")))
                .andExpect(content().string(containsString("/auth/google?role=ENTIDAD")));
        var session = new MockHttpSession();
        mvc.perform(get("/auth/google").param("role", "ENTIDAD").session(session))
                .andExpect(redirectedUrl("/oauth2/authorization/google"));
        org.assertj.core.api.Assertions.assertThat(
                session.getAttribute(ar.edu.utn.frba.dds.auth.google.GoogleLoginHandler.ROLE_KEY)).isEqualTo("ENTIDAD");
        mvc.perform(get("/oauth2/authorization/google").session(session))
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/o/oauth2/v2/auth")))
                .andExpect(header().string("Location", containsString("client_id=google-client-de-prueba")));
    }

    @Test void anInvalidWelcomeLinkSaysSo() throws Exception {
        mvc.perform(get("/auth/primer-ingreso").param("token", "no-existe")).andExpect(status().isOk())
                .andExpect(content().string(containsString("El link ya no es válido")));
    }
}
