package ar.edu.utn.frba.dds.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

/** La página de incentivos del donante, el podio de la landing y las métricas globales del administrador. */
@SpringBootTest
@AutoConfigureMockMvc
class IncentivosPaginaTest {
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
        API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor as(String role) {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario de prueba")
                .claim("role", role).claim("business_id", 1L))
                .authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    // ---- página del donante
    @Test void showsImpactRankingPositionAndTheMonthlyChart() throws Exception {
        mvc.perform(get("/donante/incentivos").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("ENTREGADAS CON ÉXITO")))
                .andExpect(content().string(containsString(">42<")))
                .andExpect(content().string(containsString("Quedaste en el puesto 3")))
                .andExpect(content().string(containsString("class=\"grafico-barras\"")))
                .andExpect(content().string(containsString("1 más que en")));
    }

    @Test void showsEachMissionWithItsStateAndWhatIsLeft() throws Exception {
        mvc.perform(get("/donante/incentivos").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Primera ayuda")))
                .andExpect(content().string(containsString("Completada")))
                .andExpect(content().string(containsString("3 de 6 bienes en una sola donación · te faltan 3")))
                .andExpect(content().string(containsString("Hace falta una donación de más de 5 bienes.")))
                .andExpect(content().string(containsString("style=\"width:50%\"")))
                .andExpect(content().string(containsString("Se desbloquea al completar la misión anterior.")))
                .andExpect(content().string(not(containsString("El progreso y las misiones pendientes aún no están disponibles"))));
        assertEquals(1, API.requests.stream().filter(r -> r.path().equals("/donantes/1/misiones/estado")).count());
    }

    @Test void theCategoryTrackerMarksPreviousCategoriesAsDone() throws Exception {
        String html = mvc.perform(get("/donante/incentivos").with(as("DONANTE"))).andReturn().getResponse()
                .getContentAsString();
        // Sostenedor es la actual: Colaborador superada, Sostenedor en curso, Transformador por venir.
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("cat-circle done\">✓"), html);
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("cat-circle pending\">2"));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("cat-circle future\">3"));
    }

    @Test void theDonorCanShowAHiddenBadge() throws Exception {
        mvc.perform(get("/donante/incentivos").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"/images/insignia-default.svg\"")))
                .andExpect(content().string(containsString("Publicada en red social el 11/10/2026")))
                .andExpect(content().string(containsString("obtuvo la insignia &quot;Solidario&quot; en DonaTrack")))
                .andExpect(content().string(containsString("action=\"/donante/incentivos/insignias/7\"")))
                .andExpect(content().string(containsString("Mostrar en mi perfil")));

        mvc.perform(post("/donante/incentivos/insignias/7").param("visible", "true").with(as("DONANTE")).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/donante/incentivos"))
                .andExpect(flash().attribute("exito", containsString("visible")));
        var patch = API.requests.stream().filter(r -> r.method().equals("PATCH")).findFirst().orElseThrow();
        assertEquals("/donantes/1/insignias/7", patch.path());
        assertEquals("{\"visible\":true}", patch.body());
    }

    @Test void onlyTheDonorChangesItsBadgesAndAlwaysWithCsrf() throws Exception {
        mvc.perform(post("/donante/incentivos/insignias/7").param("visible", "true").with(as("ENTIDAD")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/donante/incentivos/insignias/7").param("visible", "true").with(as("DONANTE")))
                .andExpect(status().isForbidden());
        org.junit.jupiter.api.Assertions.assertTrue(API.requests.stream().noneMatch(r -> r.method().equals("PATCH")));
    }

    @Test void whenIncentivosIsDownThePageStillRendersWithoutInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/donante/incentivos").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("category-tracker")))
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
    }

    // ---- landing
    @Test void theLandingShowsTheMonthlyPodiumWithCategoryAndVisibleBadges() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Donantes destacados")))
                .andExpect(content().string(containsString("Ana Destacada")))
                .andExpect(content().string(containsString("Sostenedor")))
                .andExpect(content().string(containsString("Primer aporte")))
                .andExpect(content().string(containsString("sept 2026")));
    }

    @Test void withoutPodiumTheLandingHidesTheSection() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Donantes destacados"))));
    }

    // ---- administrador
    @Test void theAdminSeesHowManyDonorsAreInEachCategory() throws Exception {
        String html = mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andReturn().getResponse().getContentAsString();
        // Cada número con su etiqueta: 6 Colaboradores, 3 Sostenedores, 0 Transformadores.
        org.junit.jupiter.api.Assertions.assertTrue(html.matches("(?s).*>6</div>\\s*<div class=\"label\">COLABORADORES<.*"), "6 colaboradores");
        org.junit.jupiter.api.Assertions.assertTrue(html.matches("(?s).*>3</div>\\s*<div class=\"label\">SOSTENEDORES<.*"), "3 sostenedores");
        org.junit.jupiter.api.Assertions.assertTrue(html.matches("(?s).*>0</div>\\s*<div class=\"label\">TRANSFORMADORES<.*"), "0 transformadores");
    }

    @Test void theAdminSeesTheGlobalEvolution() throws Exception {
        mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Evolución del sistema")))
                .andExpect(content().string(containsString(">68<")))
                .andExpect(content().string(containsString("SOSTENEDORES")))
                .andExpect(content().string(containsString("Donaciones de todo el sistema por mes")));
    }
}
