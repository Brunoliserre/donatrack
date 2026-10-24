package ar.edu.utn.frba.dds.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * El donante ve solo las necesidades que siguen abiertas y cuánto les falta; la entidad ve todas, con el progreso,
 * y las satisfechas marcadas. Datos: "Sillas para aula" (recibidas 4 de 10) y "Mesas ya cubiertas" (3 de 3).
 */
@SpringBootTest
@AutoConfigureMockMvc
class NecesidadesEstadoTest {
    private static final ApiFixture API = new ApiFixture();
    @Autowired MockMvc mvc;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    ar.edu.utn.frba.dds.web.security.AccessTokenProvider tokens;

    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("web.apis.donaciones", API::url);
        registry.add("web.apis.incentivos", API::url);
        registry.add("web.apis.logistica", API::url);
    }

    @AfterAll static void stop() { API.close(); }

    @BeforeEach void reset() {
        API.unavailable = false; API.empty = false;
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor as(String role) {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario de prueba")
                .claim("role", role).claim("business_id", 1L))
                .authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    @Test void theDonorOnlySeesOpenNeedsAndWhatIsMissing() throws Exception {
        mvc.perform(get("/donante/entidades").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("1 necesidad abierta")))
                .andExpect(content().string(containsString("Sillas para aula")))
                .andExpect(content().string(containsString("Faltan 6 de 10")))
                .andExpect(content().string(not(containsString("Mesas ya cubiertas"))))
                .andExpect(content().string(containsString("Y 1 necesidad ya cubierta.")))
                .andExpect(content().string(not(containsString("necesidades registradas"))));
    }

    @Test void theEntitySeesEveryNeedWithItsProgressAndTheSatisfiedOnesMarked() throws Exception {
        String pagina = mvc.perform(get("/entidad/necesidades").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Recibido 4 de 10 · faltan 6")))
                .andExpect(content().string(containsString("width:40%")))
                .andExpect(content().string(containsString("Recibido 3 de 3")))
                .andExpect(content().string(containsString("Satisfecha")))
                .andExpect(content().string(not(containsString("no publicados"))))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(pagina.indexOf("Sillas para aula"))
                .as("las abiertas van primero").isLessThan(pagina.indexOf("Mesas ya cubiertas"));
    }
}
