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

/** Los formularios sugieren las categorías y subcategorías que ya existen, y sin catálogo siguen funcionando. */
@SpringBootTest
@AutoConfigureMockMvc
class CatalogoSugerenciasTest {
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
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario").claim("role", role)
                .claim("business_id", 1L)).authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    @Test void theEntityNeedFormSuggestsTheCatalog() throws Exception {
        mvc.perform(get("/entidad/necesidades").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("list=\"lista-subcategorias\"")))
                .andExpect(content().string(containsString("list=\"lista-categorias\"")))
                .andExpect(content().string(containsString("<option value=\"Frazadas\" label=\"Abrigo\" data-categoria=\"Abrigo\" data-perecedera=\"false\"></option>")))
                .andExpect(content().string(containsString("<option value=\"Mobiliario\" data-sabe-estado=\"true\"></option>")));
    }

    @Test void theNeedFormMarksTheRequiredFieldsAndOnlyAsksTheRecurringOnesWhenTheyApply() throws Exception {
        mvc.perform(get("/entidad/necesidades").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("aria-describedby=\"categoria-ayuda categoria-error\"")))
                .andExpect(content().string(containsString("id=\"tipo-ayuda\"")))
                // Los de recurrencia se exigen solo si es recurrente (app.js les pone required al elegirla).
                .andExpect(content().string(containsString("data-recurring-campo")))
                .andExpect(content().string(not(containsString("data-recurring-campo required"))));
    }

    @Test void theDonationFormSuggestsTheCatalog() throws Exception {
        mvc.perform(get("/admin/registrar-donante").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("list=\"lista-subcategorias\"")))
                .andExpect(content().string(containsString("<option value=\"Sillas\" label=\"Mobiliario\" data-categoria=\"Mobiliario\" data-perecedera=\"false\"></option>")));
    }

    @Test void theSubcategoryFilterOffersTheCatalogGroupedByCategory() throws Exception {
        mvc.perform(get("/admin/estado-donaciones").param("subcategoria", "sillas").with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<select name=\"subcategoria\" id=\"subcategoria\">")))
                .andExpect(content().string(containsString("<optgroup label=\"Mobiliario\">")))
                .andExpect(content().string(containsString("<option value=\"Sillas\" selected=\"selected\">Sillas</option>")));
        mvc.perform(get("/donante/donaciones").with(as("DONANTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("<optgroup label=\"Abrigo\">")));
    }

    @Test void withoutTheCatalogTheFilterIsFreeText() throws Exception {
        API.empty = true;
        mvc.perform(get("/admin/estado-donaciones").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("<input id=\"subcategoria\" name=\"subcategoria\"")));
    }

    /** Regresión: un <input> suelto en fragments/forms.html se colaba después de cada campo "forms :: input(...)". */
    @Test void eachFieldRendersASingleInput() throws Exception {
        String registro = mvc.perform(get("/admin/registrar-donante").with(as("ADMIN")))
                .andReturn().getResponse().getContentAsString();
        String necesidades = mvc.perform(get("/entidad/necesidades").with(as("ENTIDAD")))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(registro.split("name=\"email\"", -1)).hasSize(2);
        org.assertj.core.api.Assertions.assertThat(registro.split("name=\"rubro\"", -1)).hasSize(2);
        org.assertj.core.api.Assertions.assertThat(necesidades.split("name=\"descripcion\"", -1)).hasSize(2);
    }

    @Test void theDonorFormsAreCollapsibleAndMarkTheFieldsOfEachPersonType() throws Exception {
        mvc.perform(get("/admin/registrar-donante").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("<summary><h2>Registrar donante</h2></summary>")))
                .andExpect(content().string(containsString("<summary><h2>Registrar donación</h2></summary>")))
                .andExpect(content().string(containsString("data-solo-tipo=\"JURIDICO\"")))
                .andExpect(content().string(containsString("data-solo-tipo=\"HUMANO\"")));
    }

    @Test void withoutTheCatalogTheFormsStillWork() throws Exception {
        API.empty = true;
        mvc.perform(get("/entidad/necesidades").with(as("ENTIDAD"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrar necesidad")));
    }
}
