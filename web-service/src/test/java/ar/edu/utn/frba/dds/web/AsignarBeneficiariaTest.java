package ar.edu.utn.frba.dds.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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

/** Cada propuesta dice a qué entidad va y cuánto le falta; sin propuestas, la pantalla explica por qué. */
@SpringBootTest
@AutoConfigureMockMvc
class AsignarBeneficiariaTest {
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
        API.unavailable = false; API.empty = false; API.rankingVacio = false;
        API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor admin() {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Admin").claim("role", "ADMIN")
                .claim("business_id", 1L)).authorities(AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
    }

    @Test void eachProposalShowsTheEntityWhatIsMissingAndTheCompatibility() throws Exception {
        mvc.perform(get("/admin/asignar-beneficiaria").param("donacionId", "10").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1. Escuela real")))
                .andExpect(content().string(containsString("Faltan 6 de 10 · Compatibilidad 90%")))
                .andExpect(content().string(containsString("subcategoría «Sillas»")))
                .andExpect(content().string(not(containsString("todavía no identifica la entidad"))));
    }

    @Test void withoutProposalsItExplainsWhyAndWhatIsInDemand() throws Exception {
        API.rankingVacio = true;
        mvc.perform(get("/admin/asignar-beneficiaria").param("donacionId", "10").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ninguna entidad tiene una necesidad abierta de la subcategoría «Sillas».")))
                .andExpect(content().string(containsString("Hoy hay necesidades abiertas de: Sillas.")))
                .andExpect(content().string(not(containsString("Mesas"))));   // la necesidad de mesas ya está cubierta
    }

    @Test void confirmingSaysWhereTheDonationWent() throws Exception {
        mvc.perform(post("/admin/asignar-beneficiaria/confirmar").with(admin()).with(csrf())
                        .param("donacionId", "10").param("necesidadId", "5").param("entidad", "Escuela real"))
                .andExpect(redirectedUrl("/admin/asignar-beneficiaria"))
                .andExpect(flash().attribute("exito", containsString("Donación #10 asignada a Escuela real")));
        assertThat(API.requests).anySatisfy(r -> assertThat(r.path()).isEqualTo("/donaciones/10/confirmar-asignacion/5"));
    }
}
