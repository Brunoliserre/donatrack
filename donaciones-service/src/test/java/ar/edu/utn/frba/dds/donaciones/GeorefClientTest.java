package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.donaciones.services.GeorefClient;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** La dirección de la entidad se ubica con Georef; la provincia sale de lo que va después de la coma. */
@DisplayName("Geocodificación con Georef")
class GeorefClientTest {

    private HttpServer servidor;
    private final List<String> consultas = new CopyOnWriteArrayList<>();
    private volatile String respuesta = "{\"cantidad\":1,\"direcciones\":[{\"ubicacion\":{\"lat\":-34.6038,\"lon\":-58.3841}}]}";

    @BeforeEach
    void levantar() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/direcciones", exchange -> {
            consultas.add(URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, cuerpo.length);
            exchange.getResponseBody().write(cuerpo);
            exchange.close();
        });
        servidor.start();
    }

    @AfterEach
    void bajar() { servidor.stop(0); }

    private GeorefClient cliente(String url) {
        return new GeorefClient(url, true, "02");
    }

    private String url() { return "http://127.0.0.1:" + servidor.getAddress().getPort(); }

    @Test
    @DisplayName("lo que va después de la coma se manda como provincia")
    void provinciaDespuesDeLaComa() {
        var coordenadas = cliente(url()).geocodificar("Av. Corrientes 1234, CABA").orElseThrow();

        assertEquals(-34.6038, coordenadas.latitud());
        assertEquals(-58.3841, coordenadas.longitud());
        assertTrue(consultas.get(0).contains("direccion=Av. Corrientes 1234"), consultas.get(0));
        assertTrue(consultas.get(0).contains("provincia=CABA"), consultas.get(0));
    }

    @Test
    @DisplayName("sin provincia en la dirección se busca en la por defecto")
    void provinciaPorDefecto() {
        cliente(url()).geocodificar("Medrano 951");

        assertTrue(consultas.get(0).contains("provincia=02"), consultas.get(0));
    }

    @Test
    @DisplayName("si no la encuentra, o Georef no responde, queda sin ubicación sin romper nada")
    void sinResultadoOCaido() {
        respuesta = "{\"cantidad\":0,\"direcciones\":[]}";
        assertTrue(cliente(url()).geocodificar("Calle Falsa 123, CABA").isEmpty());
        assertEquals(2, consultas.size(), "prueba con la provincia indicada y después con la por defecto");

        assertTrue(cliente("http://127.0.0.1:1").geocodificar("Medrano 951").isEmpty());
        assertTrue(cliente(url()).geocodificar("  ").isEmpty());
    }
}
