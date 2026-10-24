package ar.edu.utn.frba.dds.web;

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

/** "Cambiar estado" ofrece solo lo que el estado actual admite, y un rechazo del dominio se explica (no es un 500). */
@SpringBootTest
@AutoConfigureMockMvc
class EstadoDonacionAccionesTest {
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
        API.unavailable = false; API.empty = false; API.transicionInvalida = false; API.donacionEnDeposito = false;
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor admin() {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Admin").claim("role", "ADMIN")
                .claim("business_id", 1L)).authorities(AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
    }

    @Test void anAssignedDonationOffersOnlyItsNextSteps() throws Exception {
        mvc.perform(get("/admin/estado-donaciones").with(admin())).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("value=\"lista-para-entregar\""))))   // la pone la planificación
                .andExpect(content().string(containsString("sola cuando se")))
                .andExpect(content().string(containsString("value=\"marcar-vencida\"")))
                .andExpect(content().string(not(containsString("value=\"confirmar-entrega\""))))
                .andExpect(content().string(not(containsString("value=\"iniciar-traslado\""))));
    }

    @Test void aDonationInTheDepotPointsToAssignmentInsteadOfDelivery() throws Exception {
        API.donacionEnDeposito = true;
        mvc.perform(get("/admin/estado-donaciones").with(admin())).andExpect(status().isOk())
                .andExpect(content().string(containsString("asignala a una")))
                .andExpect(content().string(containsString("/admin/asignar-beneficiaria?donacionId=10")))
                .andExpect(content().string(containsString("value=\"marcar-vencida\"")))
                .andExpect(content().string(not(containsString("value=\"lista-para-entregar\""))));
    }

    @Test void theManualReadyForDeliveryActionIsNoLongerAccepted() throws Exception {
        mvc.perform(post("/admin/donaciones/10/estado").with(admin()).with(csrf()).param("accion", "lista-para-entregar"))
                .andExpect(status().isBadRequest());
    }

    @Test void aTransitionRejectedByTheDomainIsExplained() throws Exception {
        API.transicionInvalida = true;
        mvc.perform(post("/admin/donaciones/10/estado").with(admin()).with(csrf()).param("accion", "iniciar-traslado"))
                .andExpect(redirectedUrl("/admin/estado-donaciones"))
                .andExpect(flash().attribute("error", containsString("no puede pasar a ese estado")))
                .andExpect(flash().attribute("error", not(containsString("must-not-be-rendered"))));
    }
}
