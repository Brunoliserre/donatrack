package ar.edu.utn.frba.dds.donaciones.services;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Convierte la dirección de una entidad en coordenadas con Georef, la API pública de normalización de direcciones del
 * gobierno argentino (https://apis.datos.gob.ar/georef). Logística las necesita para planificar las rutas.
 *
 * Georef no interpreta lo que va después de una coma ("Av. Corrientes 1234, CABA" la ubicaba en Santa Fe), así que eso
 * se le pasa como provincia; sin provincia se busca en la por defecto (la del depósito). No se busca en todo el país:
 * una calle con el mismo nombre en otra provincia daría una ubicación equivocada, y es preferible no tener ninguna.
 * Nunca lanza: si Georef no responde o no encuentra la dirección, devuelve vacío.
 */
@Component
public class GeorefClient {
    private static final Logger log = LoggerFactory.getLogger(GeorefClient.class);

    public record Coordenadas(double latitud, double longitud) { }

    private static final String NOMINATIM_USER_AGENT = "DonaTrack-UTN/1.0";

    private final RestClient http;
    private final RestClient nominatimHttp;
    private final boolean habilitado;
    private final String provinciaPorDefecto;

    public GeorefClient(String url, boolean habilitado, String provinciaPorDefecto) {
        this(url, habilitado, provinciaPorDefecto, "");
    }

    @Autowired
    public GeorefClient(@Value("${georef.url}") String url,
            @Value("${georef.habilitado:true}") boolean habilitado,
            @Value("${georef.provincia-por-defecto:02}") String provinciaPorDefecto,
            @Value("${nominatim.url:https://nominatim.openstreetmap.org}") String nominatimUrl) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();

        if (nominatimUrl == null || nominatimUrl.isBlank()) {
            this.nominatimHttp = null;
        } else {
            var nominatimFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5)).build());
            nominatimFactory.setReadTimeout(Duration.ofSeconds(5));
            this.nominatimHttp = RestClient.builder()
                    .baseUrl(nominatimUrl)
                    .defaultHeader("User-Agent", NOMINATIM_USER_AGENT)
                    .requestFactory(nominatimFactory)
                    .build();
        }
        this.habilitado = habilitado;
        this.provinciaPorDefecto = provinciaPorDefecto;
    }

    public Optional<Coordenadas> geocodificar(String direccion) {
        if (!habilitado || direccion == null || direccion.isBlank()) return Optional.empty();
        String[] partes = direccion.split(",", 2);
        String calle = partes[0].trim();
        if (partes.length > 1 && !partes[1].isBlank()) {
            String provincia = partes[1].contains(",") ? partes[1].substring(partes[1].lastIndexOf(',') + 1) : partes[1];
            Optional<Coordenadas> conProvincia = buscar(calle, provincia.trim());
            if (conProvincia.isPresent()) return conProvincia;
        }
        Optional<Coordenadas> conDefecto = buscar(calle, provinciaPorDefecto);
        if (conDefecto.isPresent()) return conDefecto;
        return buscarNominatim(direccion.trim());
    }

    @SuppressWarnings("unchecked")
    private Optional<Coordenadas> buscar(String calle, String provincia) {
        try {
            Map<String, Object> respuesta = http.get()
                    .uri(u -> u.path("/direcciones").queryParam("direccion", calle).queryParam("provincia", provincia)
                            .queryParam("max", 1).build())
                    .retrieve().body(Map.class);
            List<Map<String, Object>> direcciones = respuesta == null ? null
                    : (List<Map<String, Object>>) respuesta.get("direcciones");
            if (direcciones == null || direcciones.isEmpty()) return Optional.empty();
            Map<String, Object> ubicacion = (Map<String, Object>) direcciones.get(0).get("ubicacion");
            if (ubicacion == null || ubicacion.get("lat") == null || ubicacion.get("lon") == null) return Optional.empty();
            return Optional.of(new Coordenadas(((Number) ubicacion.get("lat")).doubleValue(),
                    ((Number) ubicacion.get("lon")).doubleValue()));
        } catch (RestClientException | ClassCastException e) {
            log.warn("No se pudo geocodificar '{}' ({}): {}", calle, provincia, e.getMessage());
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    private Optional<Coordenadas> buscarNominatim(String direccion) {
        if (nominatimHttp == null) return Optional.empty();
        try {
            List<Map<String, Object>> resultados = nominatimHttp.get()
                    .uri(u -> u.path("/search")
                            .queryParam("q", direccion + ", Argentina")
                            .queryParam("format", "json")
                            .queryParam("limit", 1)
                            .queryParam("countrycodes", "ar")
                            .build())
                    .retrieve().body(List.class);
            if (resultados == null || resultados.isEmpty()) return Optional.empty();
            Map<String, Object> primero = resultados.get(0);
            Object lat = primero.get("lat");
            Object lon = primero.get("lon");
            if (lat == null || lon == null) return Optional.empty();
            return Optional.of(new Coordenadas(
                    Double.parseDouble(lat.toString()),
                    Double.parseDouble(lon.toString())));
        } catch (RestClientException | ClassCastException | NumberFormatException e) {
            log.warn("No se pudo geocodificar '{}' con Nominatim: {}", direccion, e.getMessage());
            return Optional.empty();
        }
    }
}
