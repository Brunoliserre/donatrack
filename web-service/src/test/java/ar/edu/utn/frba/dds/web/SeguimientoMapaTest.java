package ar.edu.utn.frba.dds.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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

/** El mapa de seguimiento: la página, el JSON con el que se refresca y quién puede pedirlos. */
@SpringBootTest
@AutoConfigureMockMvc
class SeguimientoMapaTest {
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
        API.unavailable = false; API.empty = false; API.seguimientoCaido = false; API.seguimientoSinUbicacion = false;
        API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor as(String role) { return as(role, 1L); }

    private RequestPostProcessor as(String role, long id) {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario de prueba")
                .claim("role", role).claim("business_id", id))
                .authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    private long consultasDeSeguimiento() {
        return API.requests.stream().filter(r -> r.path().equals("/rutas/ruta1/seguimiento")).count();
    }

    // ---- la página
    @Test void donorPageShowsTheMapAndTheTruckOfItsDelivery() throws Exception {
        mvc.perform(get("/donante/seguimiento").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"mapaSeguimiento\"")))
                .andExpect(content().string(containsString("data-url=\"/donante/seguimiento/ubicaciones\"")))
                .andExpect(content().string(containsString("/js/leaflet/leaflet.js")))
                .andExpect(content().string(containsString("/js/seguimiento.js")))
                .andExpect(content().string(containsString("/css/leaflet/leaflet.css")))
                .andExpect(content().string(containsString("AA123BB")))
                .andExpect(content().string(containsString("Última actualización: 23/10/2026 15:30:00")))
                .andExpect(content().string(not(containsString("Ubicación GPS no disponible"))));
    }

    @Test void entityPageShowsTheMapWithItsOwnRefreshUrl() throws Exception {
        mvc.perform(get("/entidad/seguimiento").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-url=\"/entidad/seguimiento/ubicaciones\"")))
                .andExpect(content().string(containsString("AA123BB")));
    }

    @Test void theDonationCellShowsTheDonationAndOnlyAddsTheDeliveryCodeWhenItIsADifferentData() throws Exception {
        // En la ruta de prueba la donación es la 10 y el código de entrega es ENT-001: son datos distintos.
        mvc.perform(get("/donante/seguimiento").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Donación #10 · Entrega ENT-001")))
                .andExpect(content().string(not(containsString("Donación / Entrega"))))
                .andExpect(content().string(not(containsString("10 · ENT-001"))));
    }

    @Test void thePageCountsOnlyTheOwnDeliveriesNotTheWholeRoute() throws Exception {
        mvc.perform(get("/entidad/seguimiento").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Tus entregas con este camión: 0 de 1 completadas")))
                .andExpect(content().string(not(containsString("Avance"))));
    }

    @Test void theTruckPlateReplacesTheInternalIdInEachDelivery() throws Exception {
        mvc.perform(get("/donante/seguimiento").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString(">cam1<"))));
    }

    @Test void thePageAsksLogisticsForTheGpsOfItsActiveRoute() throws Exception {
        mvc.perform(get("/donante/seguimiento").with(as("DONANTE"))).andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals(1, consultasDeSeguimiento());
    }

    // ---- el JSON con el que se refresca
    @Test void donorRefreshReturnsTheTruckPosition() throws Exception {
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].rutaIds[0]").value("ruta1"))
                .andExpect(jsonPath("$[0].rutaId").doesNotExist())
                .andExpect(jsonPath("$[0].patente").value("AA123BB"))
                .andExpect(jsonPath("$[0].latitud").value(-34.6037))
                .andExpect(jsonPath("$[0].longitud").value(-58.3816))
                .andExpect(jsonPath("$[0].velocidadKmH").value(38.5))
                .andExpect(jsonPath("$[0].fechaHora").value("2026-10-23T15:30:00"))
                .andExpect(jsonPath("$[0].entregasPropias").value(1))
                .andExpect(jsonPath("$[0].entregasCompletadas").value(0))
                .andExpect(jsonPath("$[0].avance").doesNotExist())
                .andExpect(jsonPath("$[0].error").value(nullValue()));
    }

    @Test void entityRefreshReturnsTheTruckPosition() throws Exception {
        mvc.perform(get("/entidad/seguimiento/ubicaciones").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patente").value("AA123BB"));
    }

    @Test void somebodyWithoutDeliveriesSeesNoTrucksAndTriggersNoGpsQueries() throws Exception {
        // La ruta ruta1 existe y está en camino, pero ninguna de sus entregas es de la entidad 99 ni del donante 99.
        mvc.perform(get("/entidad/seguimiento/ubicaciones").with(as("ENTIDAD", 99))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("DONANTE", 99))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        org.junit.jupiter.api.Assertions.assertEquals(0, consultasDeSeguimiento());
    }

    // ---- quién puede pedirlo
    @Test void wrongRoleIsForbidden() throws Exception {
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("ENTIDAD"))).andExpect(status().isForbidden());
        mvc.perform(get("/entidad/seguimiento/ubicaciones").with(as("DONANTE"))).andExpect(status().isForbidden());
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("ADMIN"))).andExpect(status().isForbidden());
    }

    @Test void anonymousIsSentToLoginInsteadOfGettingData() throws Exception {
        mvc.perform(get("/donante/seguimiento/ubicaciones")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/entidad/seguimiento/ubicaciones")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/donante/seguimiento")).andExpect(status().is3xxRedirection());
    }

    @Test void staticFilesOfTheMapAreServedWithoutSession() throws Exception {
        mvc.perform(get("/js/leaflet/leaflet.js")).andExpect(status().isOk());
        mvc.perform(get("/js/seguimiento.js")).andExpect(status().isOk());
        mvc.perform(get("/css/leaflet/leaflet.css")).andExpect(status().isOk());
        mvc.perform(get("/css/leaflet/images/marker-icon.png")).andExpect(status().isOk());
    }

    // ---- fallas
    @Test void aFailingTruckDoesNotBreakThePageAndDoesNotLeakInternals() throws Exception {
        API.seguimientoCaido = true;
        mvc.perform(get("/donante/seguimiento").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"mapaSeguimiento\"")))
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].latitud").value(nullValue()))
                .andExpect(jsonPath("$[0].error").isNotEmpty())
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
    }

    @Test void aTruckWithoutAnyReportIsShownAsNotLocatedYet() throws Exception {
        API.seguimientoSinUbicacion = true;
        mvc.perform(get("/donante/seguimiento").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Todavía no reportó su ubicación.")));
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patente").value("AA123BB"))
                .andExpect(jsonPath("$[0].latitud").value(nullValue()))
                .andExpect(jsonPath("$[0].error").value(nullValue()));
    }

    @Test void whenLogisticsIsDownTheRefreshAnswers503WithAJsonErrorAndNoInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/donante/seguimiento/ubicaciones").with(as("DONANTE"))).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
    }
}
