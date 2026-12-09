package ar.edu.utn.frba.dds.logistica.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.controllers.GlobalExceptionHandler;
import ar.edu.utn.frba.dds.logistica.controllers.RutaController;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.choferes.Chofer;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import ar.edu.utn.frba.dds.logistica.services.EvidenciaFotosService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import org.springframework.web.client.ResourceAccessException;

/**
 * Cada persona ve las rutas recortadas a sus entregas, y una entidad solo actúa sobre las suyas.
 * Controller y AccesoPropio reales; RutaService y DonacionesClient simulados.
 *
 * Datos: la ruta R1 lleva la entrega e1 (entidad 7, donación 11) y la e2 (entidad 8, donación 12);
 * la ruta R2 lleva solo la e3 (entidad 8, donación 13). El donante 5 es dueño de la donación 11;
 * el donante 6, de la 12 y la 13.
 */
@SpringBootTest(classes = PropiedadHttpTest.TestConfig.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PropiedadHttpTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = {
            "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
    })
    @Import({ResourceServerConfig.class, AccesoPropio.class, GlobalExceptionHandler.class, RutaController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean RutaService rutas;
    @MockitoBean EvidenciaFotosService evidencias;
    @MockitoBean DonacionesClient donaciones;
    @MockitoBean ar.edu.utn.frba.dds.logistica.repositories.ChoferRepository choferes;
    @LocalServerPort int port;

    RutaReparto r1, r2;
    Entrega e1, e2, e3;

    @BeforeEach
    void datos() {
        Mockito.reset(rutas, donaciones, choferes);
        e1 = entrega("e1", "7", "11");
        e2 = entrega("e2", "8", "12");
        e3 = entrega("e3", "8", "13");
        r1 = ruta("R1", destino(1, e1), destino(2, e2));
        r2 = ruta("R2", destino(1, e3));
        when(rutas.listarTodas()).thenReturn(List.of(r1, r2));
        when(rutas.buscarPorId("R1")).thenReturn(r1);
        when(rutas.buscarPorId("R2")).thenReturn(r2);
        when(rutas.buscarEntrega("e1")).thenReturn(e1);
        when(rutas.buscarEntrega("e2")).thenReturn(e2);
        when(rutas.buscarRutaPorEntrega("e1")).thenReturn(r1);
        when(rutas.buscarRutaPorEntrega("e3")).thenReturn(r2);
        when(rutas.confirmarRecepcion(anyString())).thenAnswer(i -> entrega(i.getArgument(0), "7", "11"));
        when(rutas.informarNoRecibida(anyString(), anyString())).thenAnswer(i -> entrega(i.getArgument(0), "7", "11"));
        when(donaciones.idsDeDonacionesDelDonante(5L)).thenReturn(Set.of("11"));
        when(donaciones.idsDeDonacionesDelDonante(6L)).thenReturn(Set.of("12", "13"));
    }

    // ---- listado

    @Test
    void entityOnlySeesTheDeliveriesForIt() throws Exception {
        JsonNode lista = listar(tokens.token("ENTIDAD", "7"));
        assertEquals(List.of("R1"), idsDeRutas(lista));
        assertEquals(List.of("e1"), idsDeEntregas(lista));
    }

    @Test
    void entityWithDeliveriesInSeveralRoutesSeesEachTrimmed() throws Exception {
        JsonNode lista = listar(tokens.token("ENTIDAD", "8"));
        assertEquals(List.of("R1", "R2"), idsDeRutas(lista));
        assertEquals(List.of("e2", "e3"), idsDeEntregas(lista));
    }

    @Test
    void donorOnlySeesTheDeliveriesOfItsOwnDonations() throws Exception {
        assertEquals(List.of("e1"), idsDeEntregas(listar(tokens.token("DONANTE", "5"))));
        JsonNode delSeis = listar(tokens.token("DONANTE", "6"));
        assertEquals(List.of("R1", "R2"), idsDeRutas(delSeis));
        assertEquals(List.of("e2", "e3"), idsDeEntregas(delSeis));
    }

    @Test
    void adminSeesEverythingUntouched() throws Exception {
        JsonNode lista = listar(tokens.token("ADMIN", "1"));
        assertEquals(List.of("R1", "R2"), idsDeRutas(lista));
        assertEquals(List.of("e1", "e2", "e3"), idsDeEntregas(lista));
    }

    @Test
    void trimmingNeverModifiesTheStoredRoutes() throws Exception {
        listar(tokens.token("ENTIDAD", "7"));
        assertEquals(2, r1.obtenerEntregas().size(), "la ruta original conserva todas sus entregas");
    }

    @Test
    void personWithNoDeliveriesGetsAnEmptyList() throws Exception {
        assertEquals(List.of(), idsDeRutas(listar(tokens.token("ENTIDAD", "99"))));
        when(donaciones.idsDeDonacionesDelDonante(9L)).thenReturn(Set.of());
        assertEquals(List.of(), idsDeRutas(listar(tokens.token("DONANTE", "9"))));
    }

    @Test
    void anotherEntitysDataIsNotInTheRawResponse() throws Exception {
        String cuerpo = send("GET", "/rutas", tokens.token("ENTIDAD", "7"), null).body();
        assertFalse(cuerpo.contains("\"e2\""), cuerpo);
        assertFalse(cuerpo.contains("\"e3\""), cuerpo);
        assertTrue(cuerpo.contains("\"e1\""), cuerpo);
    }

    @Test
    void ifDonationsCannotBeReachedTheDonorGetsNothingNotEverything() throws Exception {
        when(donaciones.idsDeDonacionesDelDonante(5L)).thenThrow(new ResourceAccessException("caído"));
        HttpResponse<String> r = send("GET", "/rutas", tokens.token("DONANTE", "5"), null);
        assertEquals(503, r.statusCode());
        assertFalse(r.body().contains("e1") || r.body().contains("e2"), r.body());
    }

    // ---- una ruta por id

    @Test
    void routeByIdIsTrimmedForTheCaller() throws Exception {
        HttpResponse<String> r = send("GET", "/rutas/R1", tokens.token("ENTIDAD", "7"), null);
        assertEquals(200, r.statusCode());
        assertEquals(List.of("e1"), idsDeEntregas(new ObjectMapper().readTree("[" + r.body() + "]")));
    }

    @Test
    void routeWithNothingOfTheCallerIsForbidden() throws Exception {
        assertEquals(403, send("GET", "/rutas/R2", tokens.token("ENTIDAD", "7"), null).statusCode());
        assertEquals(403, send("GET", "/rutas/R2", tokens.token("DONANTE", "5"), null).statusCode());
        assertEquals(200, send("GET", "/rutas/R2", tokens.token("ADMIN", "1"), null).statusCode());
    }

    // ---- confirmar o rechazar la recepción

    @Test
    void entityConfirmsReceptionOfItsOwnDeliveryOnly() throws Exception {
        assertEquals(200, status("POST", "/rutas/R1/entregas/e1/confirmar-recepcion", tokens.token("ENTIDAD", "7"), null));
        verify(rutas).confirmarRecepcion("e1");
        assertEquals(403, status("POST", "/rutas/R1/entregas/e2/confirmar-recepcion", tokens.token("ENTIDAD", "7"), null));
        verify(rutas, never()).confirmarRecepcion("e2");
    }

    @Test
    void entityReportsNotReceivedOnlyForItsOwnDelivery() throws Exception {
        String cuerpo = "{\"motivo\":\"no estaba\"}";
        assertEquals(200, status("POST", "/rutas/R1/entregas/e1/no-recibida", tokens.token("ENTIDAD", "7"), cuerpo));
        assertEquals(403, status("POST", "/rutas/R1/entregas/e2/no-recibida", tokens.token("ENTIDAD", "7"), cuerpo));
        verify(rutas, never()).informarNoRecibida(Mockito.eq("e2"), anyString());
    }

    @Test
    void theRouteIdInTheUrlCannotBeUsedToSneakInAnotherEntitysDelivery() throws Exception {
        // El servicio busca la entrega por su id y no por el de la ruta de la URL: el dueño sale de la entrega.
        assertEquals(403, status("POST", "/rutas/R2/entregas/e2/confirmar-recepcion", tokens.token("ENTIDAD", "7"), null));
    }

    @Test
    void adminConfirmsAnyDelivery() throws Exception {
        assertEquals(200, status("POST", "/rutas/R1/entregas/e2/confirmar-recepcion", tokens.token("ADMIN", "1"), null));
    }

    @Test
    void donorNeverConfirmsReception() throws Exception {
        assertEquals(403, status("POST", "/rutas/R1/entregas/e1/confirmar-recepcion", tokens.token("DONANTE", "5"), null));
    }

    // ---- choferes: el 20 maneja el camión de R1; el 21 no tiene camión asignado

    private void conChoferes() {
        r1.setCamionId("cam-1");
        r2.setCamionId("cam-2");
        Chofer conCamion = new Chofer();
        conCamion.setId(20L);
        conCamion.setCamionId("cam-1");
        Chofer sinCamion = new Chofer();
        sinCamion.setId(21L);
        when(choferes.findById(20L)).thenReturn(Optional.of(conCamion));
        when(choferes.findById(21L)).thenReturn(Optional.of(sinCamion));
    }

    @Test
    void driverSeesTheWholeRoutesOfItsTruckOnly() throws Exception {
        conChoferes();
        JsonNode lista = listar(tokens.token("CHOFER", "20"));
        assertEquals(List.of("R1"), idsDeRutas(lista));
        assertEquals(List.of("e1", "e2"), idsDeEntregas(lista), "la ruta entera: la va a recorrer");
        assertEquals(403, status("GET", "/rutas/R2", tokens.token("CHOFER", "20"), null));
        assertEquals(List.of(), idsDeRutas(listar(tokens.token("CHOFER", "21"))));
    }

    @Test
    void driverStartsOnlyTheRoutesOfItsTruckAndAsItself() throws Exception {
        conChoferes();
        assertEquals(200, status("POST", "/rutas/R1/iniciar", tokens.token("CHOFER", "20"),
                "{\"identificadorChofer\":\"otra-persona\"}"));
        verify(rutas).iniciarRuta("R1", "20");

        assertEquals(403, status("POST", "/rutas/R2/iniciar", tokens.token("CHOFER", "20"), null));
        assertEquals(403, status("POST", "/rutas/R1/iniciar", tokens.token("CHOFER", "21"), null));
        verify(rutas, never()).iniciarRuta(Mockito.eq("R2"), anyString());
        verify(rutas, Mockito.times(1)).iniciarRuta(anyString(), anyString());
    }

    @Test
    void aDriverWithoutAProfileGetsNothing() throws Exception {
        conChoferes();
        assertEquals(403, status("GET", "/rutas", tokens.token("CHOFER", "99"), null));
        assertEquals(403, status("POST", "/rutas/R1/iniciar", tokens.token("CHOFER", "99"), null));
    }

    @Test
    void adminStartsAnyRouteNamingTheDriver() throws Exception {
        conChoferes();
        assertEquals(200, status("POST", "/rutas/R2/iniciar", tokens.token("ADMIN", "1"),
                "{\"identificadorChofer\":\"21\"}"));
        verify(rutas).iniciarRuta("R2", "21");
    }

    @Test
    void driverReportsNotReceivedOnlyForItsTrucksDeliveries() throws Exception {
        conChoferes();
        String cuerpo = "{\"motivo\":\"domicilio cerrado\"}";
        assertEquals(200, status("POST", "/rutas/R1/entregas/e1/no-recibida", tokens.token("CHOFER", "20"), cuerpo));
        verify(rutas).informarNoRecibida("e1", "domicilio cerrado");

        assertEquals(403, status("POST", "/rutas/R2/entregas/e3/no-recibida", tokens.token("CHOFER", "20"), cuerpo));
        assertEquals(403, status("POST", "/rutas/R1/entregas/e1/no-recibida", tokens.token("CHOFER", "21"), cuerpo));
        verify(rutas, never()).informarNoRecibida(Mockito.eq("e3"), anyString());
    }

    // ---- ayudas

    private JsonNode listar(String token) throws Exception {
        HttpResponse<String> r = send("GET", "/rutas", token, null);
        assertEquals(200, r.statusCode(), r.body());
        return new ObjectMapper().readTree(r.body());
    }

    private static List<String> idsDeRutas(JsonNode rutas) {
        List<String> ids = new ArrayList<>();
        rutas.forEach(r -> ids.add(r.get("id").asText()));
        return ids;
    }

    private static List<String> idsDeEntregas(JsonNode rutas) {
        List<String> ids = new ArrayList<>();
        rutas.forEach(r -> r.get("destinos").forEach(d -> d.get("entregas").forEach(e -> ids.add(e.get("id").asText()))));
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
