package ar.edu.utn.frba.dds.web;

import ar.edu.utn.frba.dds.web.security.WebIdentity;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class MvcIntegrationTest {
    private static final ApiFixture API = new ApiFixture();
    @Autowired MockMvc mvc;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    ar.edu.utn.frba.dds.web.security.AccessTokenProvider tokens;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("web.apis.donaciones", API::url);
        registry.add("web.apis.incentivos", API::url);
        registry.add("web.apis.logistica", API::url);
        registry.add("web.apis.notificaciones", API::url);
    }

    @AfterAll static void stop() { API.close(); }
    @BeforeEach void reset() {
        API.requests.clear();
        API.rutaTerminada = false;
        API.fotosDeEvidencia = false;
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor as(String role) { return as(role, 1L); }
    private RequestPostProcessor as(String role, long id) {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario de prueba")
                .claim("role", role).claim("business_id", id))
                .authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    @ParameterizedTest
    @CsvSource({
            "/,Inicio"
    })
    void publicPagesRender(String path, String title) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().string(containsString(title)));
    }

    @ParameterizedTest
    @CsvSource({
            "DONANTE,/donante/donaciones,Mis donaciones",
            "DONANTE,/donante/donaciones/10/historial,Validada",
            "DONANTE,/donante/entidades,Escuela real",
            "DONANTE,/donante/incentivos,Primera ayuda",
            "DONANTE,/donante/seguimiento,ENT-001",
            "ADMIN,/admin/estado-donaciones,Donante real",
            "ADMIN,/admin/registrar-donante,Datos del donante",
            "ADMIN,/admin/asignar-beneficiaria?donacionId=10,Sillas para aula",
            "ADMIN,/admin/camiones,AA123BB",
            "ADMIN,/admin/ranking,Donante real",
            "ADMIN,/admin/importar-csv,Subir archivo",
            "ENTIDAD,/entidad/necesidades,Sillas para aula",
            "ENTIDAD,/entidad/donaciones,ENT-001",
            "ENTIDAD,/entidad/seguimiento,ENT-001"
    })
    void allPrivateTemplatesRenderWithApiData(String role, String path, String expected) throws Exception {
        mvc.perform(get(path).with(as(role))).andExpect(status().isOk())
                .andExpect(content().string(containsString(expected)))
                .andExpect(content().string(not(containsString("ENT-AJENA"))));
    }

    @Test
    void filtersUseIdentityAndEscapeApiContent() throws Exception {
        mvc.perform(get("/donante/donaciones").with(as("DONANTE"))
                .param("donanteId", "2").param("estado", "EN_DEPOSITO").param("subcategoria", "Sillas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert"))));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.query()).contains("donanteId=1", "estado=EN_DEPOSITO", "subcategoria=Sillas");
            assertThat(r.authorization()).isNull();
        });
    }

    @Test
    void categoryFilterKeepsOriginalSelectorAndFiltersPresentationData() throws Exception {
        mvc.perform(get("/donante/donaciones").with(as("DONANTE")).param("categoria", "Mobiliario"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Todas las categorías")))
                .andExpect(content().string(containsString("&lt;script&gt;")));
        mvc.perform(get("/donante/donaciones").with(as("DONANTE")).param("categoria", "Vestimenta"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("No hay donaciones para estos filtros")));
    }

    @Test
    void rejectsForeignDonationBeforeLoadingHistory() throws Exception {
        mvc.perform(get("/donante/donaciones/20/historial").with(as("DONANTE")))
                .andExpect(status().isForbidden());
        assertThat(API.requests).noneMatch(r -> r.path().endsWith("/historial"));
    }

    @Test
    void enforcesRoleAndCsrf() throws Exception {
        mvc.perform(get("/admin/camiones")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/camiones").with(as("DONANTE"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/camiones").with(as("ADMIN"))).andExpect(status().isForbidden());
        assertThat(API.requests).isEmpty();
    }

    @Test
    void donorRegistrationPageDefersDirectoryLoadingAndSearchesOnDemand() throws Exception {
        mvc.perform(get("/admin/registrar-donante").with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-donor-search")));
        assertThat(API.requests).noneMatch(r -> r.path().equals("/donantes"));

        mvc.perform(get("/admin/donantes/selector").with(as("ADMIN")).param("texto", "Donante"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donantes[0].nombreRazonSocial").value("Donante real"))
                .andExpect(jsonPath("$.donantes[0].tipoDocumento").value("DNI"))
                .andExpect(jsonPath("$.donantes[0].documento").value(12345678));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.path()).isEqualTo("/donantes/selector");
            assertThat(r.query()).contains("texto=Donante", "pagina=0", "tamano=20");
        });
    }

    @Test
    void invalidTruckPreservesInputWithoutWriting() throws Exception {
        mvc.perform(post("/admin/camiones").with(as("ADMIN")).with(csrf())
                .param("patente", "AB123CD").param("capacidadVolumen", "-1")
                .param("altura", "3").param("capacidadCarga", "1000"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("camionForm", "capacidadVolumen"))
                .andExpect(content().string(containsString("value=\"AB123CD\"")));
        assertThat(API.requests).noneMatch(r -> r.method().equals("POST"));
    }

    @Test
    void validTruckUsesPostRedirectGet() throws Exception {
        mvc.perform(post("/admin/camiones").with(as("ADMIN")).with(csrf())
                .param("patente", "AE999ZZ").param("capacidadVolumen", "20")
                .param("altura", "3").param("capacidadCarga", "1000"))
                .andExpect(redirectedUrl("/admin/camiones"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("POST");
            assertThat(r.path()).isEqualTo("/camiones");
            assertThat(r.body()).contains("\"patente\":\"AE999ZZ\"", "\"capacidadCarga\":1000.0");
        });
    }

    @Test
    void invalidDonorAndRecurringNeedKeepForms() throws Exception {
        mvc.perform(post("/admin/registrar-donante").with(as("ADMIN")).with(csrf())
                .param("nombreRazonSocial", "Conservar nombre").param("tipoDonante", "HUMANO"))
                .andExpect(status().isOk()).andExpect(model().attributeHasErrors("donanteForm"))
                .andExpect(content().string(containsString("Conservar nombre")));
        mvc.perform(post("/entidad/necesidades").with(as("ENTIDAD")).with(csrf())
                .param("tipo", "recurrente").param("descripcion", "Sillas").param("categoria", "Muebles")
                .param("subcategoria", "Sillas").param("cantidadRequerida", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("necesidadForm", "duracionDiasPeriodo", "fechaInicioPeriodo"));
        assertThat(API.requests).noneMatch(r -> r.method().equals("POST"));
    }

    @Test
    void aHumanDonorNeedsTheSurnameAndTheFormMarksTheRequiredFields() throws Exception {
        mvc.perform(post("/admin/registrar-donante").with(as("ADMIN")).with(csrf())
                .param("nombreRazonSocial", "Persona de prueba").param("documento", "12345678")
                .param("tipoDocumento", "DNI").param("tipoDonante", "HUMANO")
                .param("fechaNacimiento", "1990-05-20").param("direccion", "Medrano 951")
                .param("email", "persona@example.org").param("telefono", "abc"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("donanteForm", "apellido", "telefono"))
                .andExpect(content().string(containsString("Ingresá un teléfono válido, con código de área.")));
        mvc.perform(get("/admin/registrar-donante").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Los campos con <span class=\"req\">*</span> son")))
                .andExpect(content().string(containsString("id=\"direccion-ayuda\"")))
                .andExpect(content().string(containsString("aria-describedby=\"direccion-ayuda direccion-error\"")));
    }

    @Test
    void validDonorBindsIsoDateAndUsesBusinessContract() throws Exception {
        mvc.perform(post("/admin/registrar-donante").with(as("ADMIN")).with(csrf())
                .param("nombreRazonSocial", "Persona de prueba").param("apellido", "Gómez").param("documento", "12345678")
                .param("tipoDocumento", "DNI").param("tipoDonante", "HUMANO")
                .param("fechaNacimiento", "1990-05-20").param("direccion", "Medrano 951")
                .param("email", "persona@example.org"))
                .andExpect(redirectedUrl("/admin/registrar-donante"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.path()).isEqualTo("/administradores/1/registrar-donante");
            assertThat(r.body()).contains("\"fechaNacimiento\":\"1990-05-20\"", "\"mediosContactos\"");
        });
    }

    @Test
    void aLegalPersonRegistersWithItsCuitAndAHumanWithDniOrCuil() throws Exception {
        mvc.perform(post("/admin/registrar-donante").with(as("ADMIN")).with(csrf())
                .param("nombreRazonSocial", "Empresa SA").param("documento", "30712345678")
                .param("tipoDocumento", "CUIT").param("tipoDonante", "JURIDICO").param("tipoJuridico", "EMPRESA")
                .param("rubro", "Alimentos").param("direccion", "Medrano 951").param("email", "empresa@example.org"))
                .andExpect(redirectedUrl("/admin/registrar-donante"));

        mvc.perform(post("/admin/registrar-donante").with(as("ADMIN")).with(csrf())
                .param("nombreRazonSocial", "Empresa SA").param("documento", "12345678")
                .param("tipoDocumento", "DNI").param("tipoDonante", "JURIDICO").param("tipoJuridico", "EMPRESA")
                .param("direccion", "Medrano 951").param("email", "empresa@example.org"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("donanteForm", "tipoDocumento"));

        mvc.perform(post("/admin/registrar-donante").with(as("ADMIN")).with(csrf())
                .param("nombreRazonSocial", "Persona").param("documento", "20123456789")
                .param("tipoDocumento", "DNI").param("tipoDonante", "HUMANO").param("fechaNacimiento", "1990-05-20")
                .param("direccion", "Medrano 951").param("email", "persona@example.org"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("donanteForm", "documento"))
                .andExpect(content().string(containsString("El DNI tiene 7 u 8 dígitos.")));
    }

    @Test
    void recurringNeedUsesIdentityAndIsoDate() throws Exception {
        mvc.perform(post("/entidad/necesidades").with(as("ENTIDAD")).with(csrf())
                .param("entidadId", "2").param("tipo", "recurrente").param("descripcion", "Sillas")
                .param("categoria", "Mobiliario").param("subcategoria", "Sillas")
                .param("cantidadRequerida", "10").param("duracionDiasPeriodo", "7")
                .param("fechaInicioPeriodo", "2026-10-20"))
                .andExpect(redirectedUrl("/entidad/necesidades"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.path()).isEqualTo("/necesidades/entidad/1/recurrente");
            assertThat(r.body()).contains("\"duracionDiasPeriodo\":7", "\"fechaInicioPeriodo\":\"2026-10-20\"");
        });
    }

    @Test
    void donationLoadSendsEmbeddedGoodsContract() throws Exception {
        mvc.perform(post("/admin/cargar-donacion").with(as("ADMIN")).with(csrf())
                .param("donanteId", "1").param("descripcion", "Seis sillas")
                .param("bienes[0].descripcion", "Seis sillas")
                .param("bienes[0].categoria", "Mobiliario").param("bienes[0].subcategoria", "Sillas")
                .param("bienes[0].cantidad", "6").param("bienes[0].unidadMedida", "unidades").param("bienes[0].usado", "true")
                .param("bienes[0].pesoKg", "4.5").param("bienes[0].volumenM3", "0.2")
                .param("bienes[1].descripcion", "Una mesa").param("bienes[1].categoria", "Mobiliario")
                .param("bienes[1].subcategoria", "Mesas").param("bienes[1].cantidad", "1")
                .param("bienes[1].unidadMedida", "unidades"))
                .andExpect(redirectedUrl("/admin/registrar-donante"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.path()).isEqualTo("/administradores/1/carga-donacion/1");
            assertThat(r.body()).contains("\"bienes\":[", "\"cantidad\":6", "\"usado\":true", "Una mesa",
                    "\"pesoKgPorUnidad\":4.5", "\"volumenM3PorUnidad\":0.2");   // la mesa sin datos: se estiman
        });
    }

    @Test
    void malformedQuantityPreservesOtherFieldsAndIsoDate() throws Exception {
        mvc.perform(post("/entidad/necesidades").with(as("ENTIDAD")).with(csrf())
                .param("tipo", "recurrente").param("descripcion", "Conservar necesidad")
                .param("categoria", "Mobiliario").param("subcategoria", "Sillas")
                .param("cantidadRequerida", "texto").param("duracionDiasPeriodo", "7")
                .param("fechaInicioPeriodo", "2026-10-20"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("necesidadForm", "cantidadRequerida"))
                .andExpect(content().string(containsString("value=\"2026-10-20\"")))
                .andExpect(content().string(containsString("Conservar necesidad")));
        assertThat(API.requests).noneMatch(r -> r.method().equals("POST"));
    }

    @Test
    void foreignDeliveryCannotBeConfirmed() throws Exception {
        mvc.perform(post("/entidad/recepcion").with(as("ENTIDAD")).with(csrf())
                .param("rutaId", "ruta1").param("entregaId", "ent2").param("recibida", "true"))
                .andExpect(status().isForbidden());
        assertThat(API.requests).noneMatch(r -> r.method().equals("POST"));
    }

    @Test
    void ownDeliveryIsConfirmedThroughLogistics() throws Exception {
        mvc.perform(post("/entidad/recepcion").with(as("ENTIDAD")).with(csrf())
                .param("rutaId", "ruta1").param("entregaId", "ent1").param("recibida", "true"))
                .andExpect(redirectedUrl("/entidad/donaciones"));
        assertThat(API.requests).anyMatch(r -> r.method().equals("POST")
                && r.path().equals("/rutas/ruta1/entregas/ent1/confirmar-recepcion"));
    }

    @Test
    void confirmedDeliveryWithPhotosShowsPublicationControls() throws Exception {
        API.rutaTerminada = true;
        API.fotosDeEvidencia = true;

        mvc.perform(get("/entidad/donaciones").with(as("ENTIDAD")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Publicar en galería")))
                .andExpect(content().string(containsString("/entidad/entregas/ruta1/ent1/fotos/foto-1/publicacion")));
    }

    @Test void entityPhotosRespectTheLimitsBeforeReachingLogistics() throws Exception {
        var grande = new org.springframework.mock.web.MockMultipartFile("fotos", "grande.jpg", "image/jpeg",
                new byte[5 * 1024 * 1024 + 1]);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/entidad/entregas/ruta1/ent1/fotos").file(grande).with(as("ENTIDAD")).with(csrf()))
                .andExpect(redirectedUrl("/entidad/donaciones"))
                .andExpect(flash().attribute("error", "Podés cargar hasta 5 fotos por entrega, de hasta 5 MB cada una."));
    }

    @Test
    void theBellListsAndMarksTheNotificationsOfThePerson() throws Exception {
        mvc.perform(get("/notificaciones/mias").with(as("DONANTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mensaje").value("La donación fue entregada"))
                .andExpect(jsonPath("$[0].leida").value(false));
        mvc.perform(post("/notificaciones/mias/leidas").with(as("DONANTE")).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(API.requests).anyMatch(r -> r.method().equals("POST") && r.path().equals("/notificaciones/mias/leidas"));
        mvc.perform(get("/donante/donaciones").with(as("DONANTE")))
                .andExpect(content().string(containsString("data-url=\"/notificaciones/mias\"")))
                .andExpect(content().string(not(containsString("La consulta de notificaciones todavía no está disponible"))));
    }

    @Test
    void csvUploadStartsBackgroundImportAndRedirectsToStatus() throws Exception {
        mvc.perform(multipart("/admin/importar-csv")
                .file(csvFile("donantes.csv", "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                        + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n"))
                .with(as("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/importar-csv?jobId=" + ApiFixture.IMPORT_JOB_ID));

        assertThat(API.requests).anySatisfy(request -> {
            assertThat(request.method()).isEqualTo("POST");
            assertThat(request.path()).isEqualTo("/administradores/1/importar-donantes");
            assertThat(request.contentType()).startsWith("multipart/form-data");
            assertThat(request.body()).contains("filename=\"donantes.csv\"", "HUMANA,DNI,12345678");
        });
    }

    @Test
    void csvUploadRejectsNonCsvWithoutCallingTheApi() throws Exception {
        mvc.perform(multipart("/admin/importar-csv")
                .file(csvFile("donantes.txt", "contenido"))
                .with(as("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/importar-csv"));

        assertThat(API.requests).noneMatch(request -> request.method().equals("POST"));
    }

    @Test
    void csvUploadRejectsMissingFileWithoutCallingTheApi() throws Exception {
        mvc.perform(multipart("/admin/importar-csv").with(as("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/importar-csv"));

        assertThat(API.requests).noneMatch(request -> request.method().equals("POST"));
    }

    @Test
    void csvUploadShowsApiFailureWithoutConfirmingTheImport() throws Exception {
        API.unavailable = true;
        try {
            mvc.perform(multipart("/admin/importar-csv")
                    .file(csvFile("donantes.csv", "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n"))
                    .with(as("ADMIN")).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/importar-csv"))
                    .andExpect(flash().attribute("error", containsString("HTTP 503")));
        } finally {
            API.unavailable = false;
        }
    }

    @Test
    void csvStatusPageRendersCompletedJob() throws Exception {
        mvc.perform(get("/admin/importar-csv")
                .param("jobId", ApiFixture.IMPORT_JOB_ID).with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Importación completada")))
                .andExpect(content().string(containsString("Se procesaron 2 filas.")))
                .andExpect(content().string(containsString("Importar otro archivo")));
    }

    @Test
    void csvStatusPageRendersPendingJobWithoutResult() throws Exception {
        mvc.perform(get("/admin/importar-csv")
                .param("jobId", ApiFixture.IMPORT_PENDING_JOB_ID).with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Importación en curso")))
                .andExpect(content().string(containsString("La importación está en cola.")));
    }

    @Test
    void csvPollingEndpointReturnsJobJson() throws Exception {
        mvc.perform(get("/admin/importar-csv/" + ApiFixture.IMPORT_JOB_ID).with(as("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"))
                .andExpect(jsonPath("$.resultado.procesados").value(2))
                .andExpect(jsonPath("$.resultado.creados").value(1));
    }

    private static MockMultipartFile csvFile(String name, String content) {
        return new MockMultipartFile("archivo", name, "text/csv",
                content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void upstreamErrorIsExplicitAndDoesNotExposeBody() throws Exception {
        mvc.perform(get("/donante/incentivos").with(as("DONANTE", 999)))
                .andExpect(status().isOk()).andExpect(view().name("donante/incentivos"))
                .andExpect(content().string(containsString("HTTP 503")))
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
    }
}
