package ar.edu.utn.frba.dds.web;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** La landing es anónima: consume los endpoints públicos sin exigir un token de sesión. */
@SpringBootTest
@AutoConfigureMockMvc
class LandingPublicTest {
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
        API.unavailable = false;
        API.empty = false;
        API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    @Test void landingConsumesPublicEndpointsWithoutToken() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(model().attribute("totalEntregadas", 1))
                .andExpect(model().attribute("totalBienes", 6L))
                .andExpect(model().attribute("totalDonantes", 1))
                .andExpect(model().attribute("totalEntidades", 1L))
                .andExpect(model().attribute("fechasIncompletas", false));

        assertThat(API.requests).filteredOn(request -> request.path().equals("/public/landing"))
                .hasSize(2)
                .allSatisfy(request -> assertThat(request.authorization()).isNull());
    }

    @Test void landingNoLongerShowsComingSoon() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Disponible próximamente"))))
                .andExpect(content().string(not(containsString("Muy pronto vas a poder ver"))));
    }
}
