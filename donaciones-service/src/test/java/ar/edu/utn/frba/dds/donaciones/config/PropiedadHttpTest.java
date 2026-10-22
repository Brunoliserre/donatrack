package ar.edu.utn.frba.dds.donaciones.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.controllers.DonacionController;
import ar.edu.utn.frba.dds.donaciones.controllers.GlobalExceptionHandler;
import ar.edu.utn.frba.dds.donaciones.controllers.NecesidadController;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.MatchmakingService;
import ar.edu.utn.frba.dds.donaciones.services.NecesidadService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Propiedad sobre recursos identificados por su propio id: el rol correcto no alcanza si el recurso es de otro.
 * Controllers y AccesoPropio reales; servicios simulados, con objetos reales del dominio.
 */
@SpringBootTest(classes = PropiedadHttpTest.TestConfig.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PropiedadHttpTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
    @Import({ResourceServerConfig.class, AccesoPropio.class, GlobalExceptionHandler.class, NecesidadController.class,
            DonacionController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean NecesidadService necesidades;
    @MockitoBean DonacionService donaciones;
    @MockitoBean MatchmakingService matchmaking;
    @LocalServerPort int port;

    // Donación 1: del donante 7, asignada a la entidad 7. Donación 2: del donante 8, asignada a la entidad 8.
    // Donación 3: del donante 7, todavía sin asignar.
    Donacion donacion1, donacion2, sinAsignar;
    Necesidad necesidadDeLa7, necesidadDeLa8;

    @BeforeEach
    void datos() {
        Mockito.reset(necesidades, donaciones, matchmaking);
        necesidadDeLa7 = necesidad(100L, 7L);
        necesidadDeLa8 = necesidad(101L, 8L);
        donacion1 = donacion(1L, 7L, necesidadDeLa7);
        donacion2 = donacion(2L, 8L, necesidadDeLa8);
        sinAsignar = donacion(3L, 7L, null);
        when(necesidades.buscarPorId(100L)).thenReturn(necesidadDeLa7);
        when(necesidades.buscarPorId(101L)).thenReturn(necesidadDeLa8);
        when(donaciones.buscarPorId(1L)).thenReturn(donacion1);
        when(donaciones.buscarPorId(2L)).thenReturn(donacion2);
        when(donaciones.buscarPorId(3L)).thenReturn(sinAsignar);
        when(donaciones.listarFiltradas(any(), any(), any())).thenReturn(List.of(donacion1, donacion2, sinAsignar));
        when(donaciones.obtenerHistorial(anyLong())).thenReturn(List.of());
    }

    // ---- necesidades: modificar o borrar las ajenas

    @Test
    void entityDeletesItsOwnNeedButNotAnothersEntitys() throws Exception {
        assertEquals(204, status("DELETE", "/necesidades/100", tokens.token("ENTIDAD", "7"), null));
        verify(necesidades).eliminar(100L);
        assertEquals(403, status("DELETE", "/necesidades/101", tokens.token("ENTIDAD", "7"), null));
        verify(necesidades, never()).eliminar(101L);
    }

    @Test
    void entityUpdatesItsOwnNeedButNotAnothersEntitys() throws Exception {
        String cuerpo = "{\"descripcion\":\"nueva\",\"cantidadRequerida\":3}";
        assertEquals(200, status("PUT", "/necesidades/100/extraordinaria", tokens.token("ENTIDAD", "7"), cuerpo));
        assertEquals(403, status("PUT", "/necesidades/101/extraordinaria", tokens.token("ENTIDAD", "7"), cuerpo));
        verify(necesidades, never()).actualizar(Mockito.eq(101L), any());
    }

    @Test
    void adminDeletesAnyNeed() throws Exception {
        assertEquals(204, status("DELETE", "/necesidades/101", tokens.token("ADMIN", "1"), null));
    }

    @Test
    void unknownNeedIsNotFoundNotForbidden() throws Exception {
        when(necesidades.buscarPorId(999L)).thenThrow(new IllegalArgumentException("no existe"));
        assertEquals(404, status("DELETE", "/necesidades/999", tokens.token("ENTIDAD", "7"), null));
    }

    // ---- donaciones: leer las ajenas

    @Test
    void donorReadsItsOwnDonationButNotAnothers() throws Exception {
        assertEquals(200, status("GET", "/donaciones/1", tokens.token("DONANTE", "7"), null));
        assertEquals(403, status("GET", "/donaciones/2", tokens.token("DONANTE", "7"), null));
        assertEquals(200, status("GET", "/donaciones/1/historial", tokens.token("DONANTE", "7"), null));
        assertEquals(403, status("GET", "/donaciones/2/historial", tokens.token("DONANTE", "7"), null));
    }

    @Test
    void entityReadsOnlyDonationsAssignedToIt() throws Exception {
        assertEquals(200, status("GET", "/donaciones/1", tokens.token("ENTIDAD", "7"), null));
        assertEquals(403, status("GET", "/donaciones/2", tokens.token("ENTIDAD", "7"), null));
        // Sin asignar todavía: no es de ninguna entidad.
        assertEquals(403, status("GET", "/donaciones/3", tokens.token("ENTIDAD", "7"), null));
    }

    @Test
    void adminAndServiceReadAnyDonation() throws Exception {
        assertEquals(200, status("GET", "/donaciones/2", tokens.token("ADMIN", "1"), null));
        assertEquals(200, status("GET", "/donaciones/2", tokens.token("SERVICE"), null));
    }

    @Test
    void listingIsFilteredToWhatTheCallerMayRead() throws Exception {
        assertEquals(List.of(1L, 3L), idsListados(tokens.token("DONANTE", "7"), ""));
        assertEquals(List.of(2L), idsListados(tokens.token("DONANTE", "8"), ""));
        assertEquals(List.of(1L), idsListados(tokens.token("ENTIDAD", "7"), ""));
        assertEquals(List.of(1L, 2L, 3L), idsListados(tokens.token("ADMIN", "1"), ""));
        assertEquals(List.of(1L, 2L, 3L), idsListados(tokens.token("SERVICE"), ""));
    }

    @Test
    void askingForAnotherDonorsDonationsReturnsNothing() throws Exception {
        // Aunque el cliente pida el filtro de otro donante, solo se devuelve lo que puede ver.
        when(donaciones.listarFiltradas(any(), any(), Mockito.eq(8L))).thenReturn(List.of(donacion2));
        assertEquals(List.of(), idsListados(tokens.token("DONANTE", "7"), "?donanteId=8"));
    }

    // ---- ayudas

    private List<Long> idsListados(String token, String query) throws Exception {
        HttpResponse<String> r = send("GET", "/donaciones" + query, token, null);
        assertEquals(200, r.statusCode(), r.body());
        List<Long> ids = new ArrayList<>();
        new ObjectMapper().readTree(r.body()).forEach(n -> ids.add(n.get("id").asLong()));
        return ids;
    }

    private int status(String method, String path, String bearer, String body) throws Exception {
        return send(method, path, bearer, body).statusCode();
    }

    private HttpResponse<String> send(String method, String path, String bearer, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .header("Content-Type", "application/json").header("Authorization", "Bearer " + bearer);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Necesidad necesidad(Long id, Long entidadId) {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Entidad " + entidadId, "Calle 1");
        entidad.setId(entidadId);
        Subcategoria sub = new Subcategoria("abrigo", new Categoria("ropa", true), false);
        NecesidadExtraordinaria n = new NecesidadExtraordinaria(sub, "desc", 5);
        n.setId(id);
        n.setEntidadBeneficiaria(entidad);
        return n;
    }

    private static Donacion donacion(Long id, Long donanteId, Necesidad destino) {
        Subcategoria sub = new Subcategoria("abrigo", new Categoria("ropa", true), false);
        Donacion d = new Donacion(List.of(new BienUsable("Campera", "foto", sub, 1, new UnidadMedida("unidad"), true)));
        d.setId(id);
        Donante donante = new Donante();
        donante.setId(donanteId);
        d.setDonante(donante);
        if (destino != null) d.marcarAsignacionRealizada(new AsignacionDonacion(d, destino, 1.0, LocalDate.now()));
        return d;
    }
}
