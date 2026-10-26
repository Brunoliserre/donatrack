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

/**
 * El depósito, como lo describe el enunciado: se registra a la persona y enseguida se carga su donación; la carga se
 * separa en una donación por subcategoría, y el formulario de cada bien muestra solo lo que corresponde.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RegistrarDonacionFlujoTest {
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

    private RequestPostProcessor admin() {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Admin").claim("role", "ADMIN")
                .claim("business_id", 1L)).authorities(AuthorityUtils.createAuthorityList("ROLE_ADMIN"));
    }

    @Test void afterRegisteringTheDonorItsDonationFormComesWithTheDonorChosen() throws Exception {
        var flashMap = mvc.perform(post("/admin/registrar-donante").with(admin()).with(csrf())
                        .param("nombreRazonSocial", "Persona de prueba").param("apellido", "Gómez").param("documento", "12345678")
                        .param("tipoDocumento", "DNI").param("tipoDonante", "HUMANO")
                        .param("fechaNacimiento", "1990-05-20").param("direccion", "Medrano 951")
                        .param("email", "persona@example.org"))
                .andExpect(redirectedUrl("/admin/registrar-donante"))
                .andExpect(flash().attribute("exito", containsString("Ahora cargá su donación")))
                .andReturn().getFlashMap();

        mvc.perform(get("/admin/registrar-donante").with(admin()).flashAttrs(flashMap)).andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Persona de prueba\"")))
                .andExpect(content().string(containsString("name=\"donanteId\" value=\"7\"")))
                .andExpect(content().string(not(containsString("<details class=\"panel form-plegable\" open=\"open\">\n      <summary><h2>Registrar donante"))));
    }

    @Test void theLoadReportsHowItWasSplitBySubcategory() throws Exception {
        mvc.perform(post("/admin/cargar-donacion").with(admin()).with(csrf())
                        .param("donanteId", "1").param("descripcion", "Mudanza de oficina")
                        .param("bienes[0].descripcion", "Sillas").param("bienes[0].categoria", "Mobiliario")
                        .param("bienes[0].subcategoria", "Sillas").param("bienes[0].cantidad", "6")
                        .param("bienes[0].unidadMedida", "unidades")
                        .param("bienes[1].descripcion", "Mesa rectangular").param("bienes[1].categoria", "Mobiliario")
                        .param("bienes[1].subcategoria", "Mesas").param("bienes[1].cantidad", "1")
                        .param("bienes[1].unidadMedida", "unidades"))
                .andExpect(redirectedUrl("/admin/registrar-donante"))
                .andExpect(flash().attribute("exito",
                        "Carga registrada: se generaron 2 donaciones, una por subcategoría: #10 Sillas (6), #11 Mesas (1)."));
    }

    @Test void eachGoodShowsWhatTheCatalogKnowsAndNothingThatDoesNotWork() throws Exception {
        mvc.perform(get("/admin/registrar-donante").with(admin())).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-sabe-estado=\"true\"")))
                .andExpect(content().string(containsString("data-categoria=\"Abrigo\" data-perecedera=\"false\"")))
                .andExpect(content().string(containsString("data-bien-usado")))
                .andExpect(content().string(containsString("data-bien-vencimiento")))
                .andExpect(content().string(containsString("<datalist id=\"lista-unidades\">")))
                .andExpect(content().string(not(containsString("data-photo"))))
                .andExpect(content().string(not(containsString("El catálogo compartido por ID está"))));
    }

    @Test void theGoodsMarkWhatIsRequiredAndExplainEachField() throws Exception {
        mvc.perform(get("/admin/registrar-donante").with(admin())).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"bien-0-descripcion-ayuda\"")))
                .andExpect(content().string(containsString("aria-describedby=\"bien-0-peso-ayuda\"")))
                .andExpect(content().string(containsString("Peso por unidad, en kg (opcional)")))
                .andExpect(content().string(containsString("aria-describedby=\"donanteBusqueda-ayuda\"")));
        mvc.perform(post("/admin/cargar-donacion").with(admin()).with(csrf()).param("descripcion", "Mudanza")
                        .param("bienes[0].descripcion", "Sillas").param("bienes[0].categoria", "Mobiliario")
                        .param("bienes[0].subcategoria", "Sillas").param("bienes[0].cantidad", "6")
                        .param("bienes[0].unidadMedida", "unidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Elegí un donante de la lista.")));
    }
}
