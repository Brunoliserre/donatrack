package ar.edu.utn.frba.dds.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donante;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.EntradaRanking;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.RankingMensual;
import ar.edu.utn.frba.dds.web.services.RankingService;
import java.time.YearMonth;
import java.util.List;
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

/** El ranking mensual del administrador: la página con datos reales de las APIs y cómo se arman las filas. */
@SpringBootTest
@AutoConfigureMockMvc
class RankingAdminTest {
    private static final ApiFixture API = new ApiFixture();
    @Autowired MockMvc mvc;
    @Autowired RankingService rankings;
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

    private static Donante donante(long id, String nombre, String tipo) {
        return new Donante(id, nombre, tipo, null, null);
    }

    // ---- la página
    @Test void thePageShowsTheRankingWithTheNameAndTypeOfEachDonor() throws Exception {
        mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Donante real")))
                .andExpect(content().string(containsString("Humana")))
                .andExpect(content().string(containsString("🥇")))
                .andExpect(content().string(containsString("Misiones cumplidas")))
                .andExpect(content().string(containsString("Mes en curso")))
                .andExpect(content().string(not(containsString("pendiente de integración"))));
    }

    @Test void aDonorMissingFromTheRegistryIsShownByItsId() throws Exception {
        mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Donante #99")));
    }

    @Test void thePeriodIsForwardedToIncentivosAndKeptInTheForm() throws Exception {
        mvc.perform(get("/admin/ranking").param("periodo", "2026-09").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-09\"")));
        assertEquals("periodo=2026-09", API.requests.stream().filter(r -> r.path().equals("/rankings/mensual"))
                .findFirst().orElseThrow().query());
    }

    @Test void aMalformedPeriodFallsBackToTheCurrentMonthInsteadOfFailing() throws Exception {
        mvc.perform(get("/admin/ranking").param("periodo", "octubre").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"" + YearMonth.now() + "\"")));
        assertEquals("periodo=" + YearMonth.now(), API.requests.stream()
                .filter(r -> r.path().equals("/rankings/mensual")).findFirst().orElseThrow().query());
    }

    @Test void whenIncentivosIsDownThePageStillRendersWithAnErrorAndNoInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ranking mensual de donantes")))
                .andExpect(content().string(not(containsString("must-not-be-rendered"))))
                .andExpect(content().string(not(containsString("Sin donantes con actividad en este período"))));
    }

    @Test void emptyRankingShowsClearMessageAndPaginationOnNonEmpty() throws Exception {
        API.rankingMensualVacio = true;
        try {
            mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Sin donantes con actividad en este período")));
        } finally {
            API.rankingMensualVacio = false;
        }

        mvc.perform(get("/admin/ranking").param("periodo", "2026-09").param("page", "1").with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Página 1 de 1")))
                .andExpect(content().string(containsString("Anterior")))
                .andExpect(content().string(containsString("Siguiente")));
    }

    @Test void onlyAdministratorsSeeIt() throws Exception {
        mvc.perform(get("/admin/ranking").with(as("DONANTE"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/ranking").with(as("ENTIDAD"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/ranking")).andExpect(status().is3xxRedirection());
    }

    // ---- cerrar el mes a mano
    @Test void theAdminCanCloseTheMonthAndIsSentBackToTheRanking() throws Exception {
        mvc.perform(get("/admin/ranking").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/admin/ranking/cerrar\"")))
                .andExpect(content().string(containsString("Cerrar el ranking de " + YearMonth.now())));

        mvc.perform(post("/admin/ranking/cerrar").param("periodo", "2026-10").with(as("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/ranking?periodo=2026-10"))
                .andExpect(flash().attribute("exito", containsString("Se cerró el ranking de 2026-10")));
        var cierre = API.requests.stream().filter(r -> r.path().equals("/rankings/mensual/cierres")).findFirst().orElseThrow();
        assertEquals("POST", cierre.method());
        assertEquals("periodo=2026-10", cierre.query());
    }

    @Test void aFailedCloseIsReportedWithoutInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(post("/admin/ranking/cerrar").param("periodo", "2026-10").with(as("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", org.hamcrest.Matchers.not(containsString("must-not-be-rendered"))));
    }

    @Test void onlyAdministratorsCanCloseTheMonth() throws Exception {
        mvc.perform(post("/admin/ranking/cerrar").with(as("DONANTE")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/admin/ranking/cerrar").with(as("ADMIN"))).andExpect(status().isForbidden());   // sin CSRF
        org.junit.jupiter.api.Assertions.assertTrue(API.requests.stream()
                .noneMatch(r -> r.path().equals("/rankings/mensual/cierres")));
    }

    @Test void aFutureMonthHasNoCloseButton() throws Exception {
        mvc.perform(get("/admin/ranking").param("periodo", YearMonth.now().plusMonths(1).toString()).with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("action=\"/admin/ranking/cerrar\""))));
    }

    // ---- las filas
    @Test void rowsResolveNameAndTypeAndFallBackWhenTheDonorIsUnknown() {
        var ranking = new RankingMensual("2026-10", true, List.of(new EntradaRanking(1, 1L, 4, 6),
                new EntradaRanking(2, 2L, 2, 3), new EntradaRanking(3, 9L, 1, 1)));
        var filas = rankings.filas(ranking, List.of(donante(1, "Ana Pérez", "HUMANO"),
                donante(2, "Arcos S.A.", "JURIDICO")));

        assertEquals("Ana Pérez", filas.get(0).nombre());
        assertEquals("Humana", filas.get(0).tipo());
        assertEquals("Jurídica", filas.get(1).tipo());
        assertEquals("Donante #9", filas.get(2).nombre());
        assertEquals("—", filas.get(2).tipo());
        assertEquals(List.of("🥇", "🥈", "🥉"), filas.stream().map(f -> f.medalla()).toList());
    }

    @Test void fourthPlaceAndBeyondHaveNoMedal() {
        var ranking = new RankingMensual("2026-10", true, List.of(new EntradaRanking(4, 1L, 0, 0)));
        assertEquals("", rankings.filas(ranking, List.of()).get(0).medalla());
    }

    @Test void periodIsParsedOrDefaultsToTheCurrentMonth() {
        assertEquals(YearMonth.of(2026, 9), rankings.periodo("2026-09"));
        assertEquals(YearMonth.of(2026, 9), rankings.periodo(" 2026-09 "));
        for (String malo : new String[] {null, "", "  ", "octubre", "2026-13", "2026-9", "09-2026"}) {
            assertEquals(YearMonth.now(), rankings.periodo(malo), "para '" + malo + "'");
        }
    }
}
