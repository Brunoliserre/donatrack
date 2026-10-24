package ar.edu.utn.frba.dds.logistica.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.controllers.GlobalExceptionHandler;
import ar.edu.utn.frba.dds.logistica.controllers.SeguimientoController;
import ar.edu.utn.frba.dds.logistica.dto.ReporteUbicacionResponseDTO;
import ar.edu.utn.frba.dds.logistica.dto.SeguimientoRutaResponseDTO;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.services.GpsService;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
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
 * Dónde está el camión: lo ve quien espera una entrega en esa ruta y nadie más.
 * Controller y AccesoPropio reales; RutaService, GpsService y DonacionesClient simulados.
 *
 * Datos: la ruta R1 lleva la entrega e1 (entidad 7, donación 11) y la e2 (entidad 8, donación 12);
 * la ruta R2 lleva solo la e3 (entidad 8, donación 13). El donante 5 es dueño de la donación 11;
 * el donante 6, de la 12 y la 13.
 */
@SpringBootTest(classes = SeguimientoHttpTest.TestConfig.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SeguimientoHttpTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = {
            "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
    })
    @Import({ResourceServerConfig.class, AccesoPropio.class, GlobalExceptionHandler.class, SeguimientoController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();
    static final ObjectMapper json = new ObjectMapper();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean RutaService rutas;
    @MockitoBean GpsService gps;
    @MockitoBean DonacionesClient donaciones;
    @MockitoBean ar.edu.utn.frba.dds.logistica.repositories.ChoferRepository choferes;
    @LocalServerPort int port;

    @BeforeEach
    void datos() {
        Mockito.reset(rutas, gps, donaciones);
        RutaReparto r1 = ruta("R1", destino(1, entrega("e1", "7", "11")), destino(2, entrega("e2", "8", "12")));
        RutaReparto r2 = ruta("R2", destino(1, entrega("e3", "8", "13")));
        when(rutas.buscarPorId("R1")).thenReturn(r1);
        when(rutas.buscarPorId("R2")).thenReturn(r2);
        when(rutas.buscarPorId("NOEXISTE")).thenThrow(new IllegalArgumentException("Ruta no encontrada: NOEXISTE"));
        when(donaciones.idsDeDonacionesDelDonante(5L)).thenReturn(Set.of("11"));
        when(donaciones.idsDeDonacionesDelDonante(6L)).thenReturn(Set.of("12", "13"));
        when(gps.obtenerSeguimiento(anyString())).thenAnswer(i -> conUbicacion(i.getArgument(0)));
    }

    @Test
    void entityWithADeliveryInTheRouteSeesTheTruck() throws Exception {
        HttpResponse<String> respuesta = get("/rutas/R1/seguimiento", tokens.token("ENTIDAD", "7"));
        assertEquals(200, respuesta.statusCode());
        JsonNode cuerpo = json.readTree(respuesta.body());
        assertEquals("R1", cuerpo.get("rutaId").asText());
        assertEquals("AB 123 CD", cuerpo.get("patenteCamion").asText());
        assertEquals(-34.6037, cuerpo.get("ubicacion").get("latitud").asDouble(), 1e-9);
        assertEquals(-58.3816, cuerpo.get("ubicacion").get("longitud").asDouble(), 1e-9);
        assertEquals(50.0, cuerpo.get("avance").asDouble(), 1e-9);
    }

    @Test
    void theResponseNeverExposesTheGpsDeviceIdentifier() throws Exception {
        String cuerpo = get("/rutas/R1/seguimiento", tokens.token("ENTIDAD", "7")).body();
        assertFalse(cuerpo.contains("GPS-001"), cuerpo);
        assertFalse(cuerpo.contains("identificadorDispositivo"), cuerpo);
        assertEquals(Set.of("rutaId", "patenteCamion", "ubicacion", "avance"), nombres(json.readTree(cuerpo)));
        assertEquals(Set.of("latitud", "longitud", "velocidadKmH", "fechaHora"),
                nombres(json.readTree(cuerpo).get("ubicacion")));
    }

    @Test
    void entityWithoutDeliveriesInTheRouteIsDeniedAndTheGpsIsNeverAsked() throws Exception {
        assertEquals(403, get("/rutas/R2/seguimiento", tokens.token("ENTIDAD", "7")).statusCode());
        assertEquals(403, get("/rutas/R1/seguimiento", tokens.token("ENTIDAD", "99")).statusCode());
        verify(gps, never()).obtenerSeguimiento(anyString());
    }

    @Test
    void entityWithDeliveriesInSeveralRoutesSeesEach() throws Exception {
        assertEquals(200, get("/rutas/R1/seguimiento", tokens.token("ENTIDAD", "8")).statusCode());
        assertEquals(200, get("/rutas/R2/seguimiento", tokens.token("ENTIDAD", "8")).statusCode());
    }

    @Test
    void donorSeesOnlyTheRoutesCarryingItsOwnDonations() throws Exception {
        assertEquals(200, get("/rutas/R1/seguimiento", tokens.token("DONANTE", "5")).statusCode());
        assertEquals(403, get("/rutas/R2/seguimiento", tokens.token("DONANTE", "5")).statusCode());
        assertEquals(200, get("/rutas/R2/seguimiento", tokens.token("DONANTE", "6")).statusCode());
    }

    @Test
    void adminSeesAnyRoute() throws Exception {
        assertEquals(200, get("/rutas/R1/seguimiento", tokens.token("ADMIN", "1")).statusCode());
        assertEquals(200, get("/rutas/R2/seguimiento", tokens.token("ADMIN", "1")).statusCode());
    }

    @Test
    void serviceTokenCannotReadIt() throws Exception {
        assertEquals(403, get("/rutas/R1/seguimiento", tokens.token("SERVICE")).statusCode());
    }

    @Test
    void withoutTokenOrWithAForgedOneIsUnauthorized() throws Exception {
        assertEquals(401, get("/rutas/R1/seguimiento", null).statusCode());
        assertEquals(401, get("/rutas/R1/seguimiento", tokens.forged("ADMIN")).statusCode());
    }

    @Test
    void routeWithoutAnyGpsReportYieldsANullLocationNotAnError() throws Exception {
        when(gps.obtenerSeguimiento("R1")).thenReturn(new SeguimientoRutaResponseDTO("R1", "AB 123 CD", null, 0.0));
        JsonNode cuerpo = json.readTree(get("/rutas/R1/seguimiento", tokens.token("ENTIDAD", "7")).body());
        assertTrue(cuerpo.get("ubicacion").isNull());
        assertEquals("AB 123 CD", cuerpo.get("patenteCamion").asText());
    }

    @Test
    void unknownRouteIsABadRequestLikeTheRestOfTheService() throws Exception {
        assertEquals(400, get("/rutas/NOEXISTE/seguimiento", tokens.token("ADMIN", "1")).statusCode());
    }

    // ---- ayudas
    private static SeguimientoRutaResponseDTO conUbicacion(String rutaId) {
        return new SeguimientoRutaResponseDTO(rutaId, "AB 123 CD",
                new ReporteUbicacionResponseDTO("GPS-001", -34.6037, -58.3816, 38.5, LocalDateTime.of(2026, 10, 23, 15, 30)),
                50.0);
    }

    private static Set<String> nombres(JsonNode nodo) {
        Set<String> nombres = new java.util.TreeSet<>();
        nodo.fieldNames().forEachRemaining(nombres::add);
        return nombres;
    }

    private HttpResponse<String> get(String path, String bearer) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Entrega entrega(String id, String entidadId, String donacionId) {
        Entrega e = new Entrega();
        e.setId(id);
        e.setCodigoEntrega(donacionId);
        e.setDonacionId(donacionId);
        e.setEntidadBeneficiariaId(entidadId);
        return e;
    }

    private static DestinoRuta destino(int orden, Entrega... entregas) {
        DestinoRuta d = new DestinoRuta();
        d.setOrden(orden);
        for (Entrega e : entregas) d.agregarEntrega(e);
        return d;
    }

    private static RutaReparto ruta(String id, DestinoRuta... destinos) {
        RutaReparto r = new RutaReparto();
        r.setId(id);
        for (DestinoRuta d : destinos) r.agregarDestino(d);
        return r;
    }
}
