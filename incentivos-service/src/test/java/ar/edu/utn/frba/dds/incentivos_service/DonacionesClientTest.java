package ar.edu.utn.frba.dds.incentivos_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.incentivos_service.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;

/** El cliente contra el JSON tal como lo publica donaciones (antes leía un campo de estado que no existe). */
@DisplayName("DonacionesClient con las respuestas reales de donaciones")
class DonacionesClientTest {

    // Copiado de GET /donaciones?donanteId= del servicio real (recortado a los campos que importan).
    private static final String DONACIONES = """
            [{"id":59,"cantidad":3,"estado":{"tipo":"ENTREGADA"},"fechaDeAsignacion":"2026-10-23",
              "entidadBeneficiariaDestino":"Comedor Norte",
              "subcategoria":{"nombre":"Mobiliario de prueba","categoria":{"nombre":"Muebles","sabeEstado":true}},
              "historialEstados":[{"fecha":"2026-10-23","estadoNuevo":"ENTREGADA"}]},
             {"id":60,"cantidad":2,"estado":{"tipo":"EN_DEPOSITO"},"fechaDeAsignacion":null,
              "subcategoria":{"nombre":"Camperas","categoria":{"nombre":"Ropa"}},"historialEstados":[]},
             {"id":61,"cantidad":1,"estado":{"tipo":"UN_ESTADO_NUEVO"},"fechaDeAsignacion":"2026-10-01"}]
            """;

    private HttpServer servidor;
    private DonacionesClient cliente;

    @BeforeEach
    void levantar() throws Exception {
        Map<String, String> respuestas = Map.of(
                "/donaciones", DONACIONES,
                "/donantes/8", "{\"id\":8,\"nombreRazonSocial\":\"Ana Pérez\",\"tipoDonante\":\"HUMANO\"}");
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", exchange -> {
            byte[] cuerpo = respuestas.getOrDefault(exchange.getRequestURI().getPath(), "{}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, cuerpo.length);
            exchange.getResponseBody().write(cuerpo);
            exchange.close();
        });
        servidor.start();

        ServiceTokenInterceptor token = mock(ServiceTokenInterceptor.class);
        when(token.intercept(any(), any(), any())).thenAnswer(llamada -> llamada.getArgument(2, ClientHttpRequestExecution.class)
                .execute(llamada.getArgument(0, HttpRequest.class), llamada.getArgument(1, byte[].class)));
        cliente = new DonacionesClient("http://127.0.0.1:" + servidor.getAddress().getPort(), token);
    }

    @AfterEach
    void bajar() { servidor.stop(0); }

    @Test
    @DisplayName("lee el estado del objeto estado.tipo, y la categoría además de la subcategoría")
    void leeEstadoYCategoria() {
        var donaciones = cliente.obtenerDonacionesDeDonante(8L);

        assertEquals(3, donaciones.size());
        assertEquals(EstadoDonacion.ENTREGADA, donaciones.get(0).getEstado());
        assertEquals("Muebles", donaciones.get(0).getCategoria());
        assertEquals("Mobiliario de prueba", donaciones.get(0).getSubcategoria());
        assertEquals(LocalDate.of(2026, 10, 23), donaciones.get(0).getFechaDeAsignacion());
        assertEquals(EstadoDonacion.EN_DEPOSITO, donaciones.get(1).getEstado());
        assertNull(donaciones.get(1).getFechaDeAsignacion());
    }

    @Test
    @DisplayName("un estado que incentivos no conoce no rompe la lectura")
    void estadoDesconocido() {
        assertNull(cliente.obtenerDonacionesDeDonante(8L).get(2).getEstado());
    }

    @Test
    @DisplayName("trae el nombre real del donante")
    void nombreDelDonante() {
        assertEquals("Ana Pérez", cliente.obtenerNombreDonante(8L));
    }
}
