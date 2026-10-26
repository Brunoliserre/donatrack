package ar.edu.utn.frba.dds.auth.registration;

import ar.edu.utn.frba.dds.auth.config.ServiceTokenInterceptor;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonCreator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProfileProvisioner {
    private final RestClient http;
    public ProfileProvisioner(RestClient.Builder builder, @Value("${auth.donaciones-url}") String url,
            ServiceTokenInterceptor token) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        http = builder.baseUrl(url).requestFactory(factory).requestInterceptor(token).build();
    }
    public long create(RegistrationForm form) {
        Map<String, Object> body = new LinkedHashMap<>();
        String path;
        if ("ENTIDAD".equals(form.getRole())) {
            path = "/entidades-beneficiarias";
            body.put("razonSocial", form.displayName());
            body.put("direccion", form.getDireccion());
            body.put("representantes", List.of(Map.of("nombre", form.displayName(), "mediosContacto", contacts(form))));
        } else {
            path = "/donantes";
            boolean legal = "juridica".equals(form.getPersona());
            body.put("nombreRazonSocial", form.displayName());
            body.put("tipoDonante", legal ? "JURIDICO" : "HUMANO");
            body.put("tipoDocumento", legal ? "CUIT" : form.getTipoDocumento());
            body.put("documento", Long.parseLong(legal ? form.getCuit() : form.getDocumento()));
            body.put("direccion", form.getDireccion());
            body.put("genero", form.getGenero());
            if (!legal) body.put("fechaNacimiento", form.getFechaNacimiento());
            body.put("rubro", form.getRubro());
            body.put("mediosContactos", contacts(form));
        }
        var response = http.post().uri(path).body(body).retrieve().body(ProfileResponse.class);
        if (response == null || response.id() == null || response.id() <= 0) {
            throw new IllegalStateException("La API no devolvió un identificador de perfil válido");
        }
        return response.id();
    }
    private List<Map<String, Object>> contacts(RegistrationForm form) {
        List<Map<String, Object>> values = new ArrayList<>();
        for (int i = 0; i < form.getContacts().size(); i++) {
            var contact = form.getContacts().get(i);
            if (contact.getDetalle() != null && !contact.getDetalle().isBlank()) {
                values.add(Map.of("tipo", contact.getTipo(), "detalle", contact.getDetalle(),
                        "esPredeterminado", i == form.getDefaultContact()));
            }
        }
        if (values.stream().noneMatch(c -> c.get("tipo").equals("EMAIL"))) {
            values.add(Map.of("tipo", "EMAIL", "detalle", form.getEmail(), "esPredeterminado", values.isEmpty()));
        }
        return values;
    }
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static final class ProfileResponse {
        private final Long id;

        @java.beans.ConstructorProperties({"id"})
        @JsonCreator
        public ProfileResponse(Long id) { this.id = id; }

        public Long id() { return id; }
    }
}
