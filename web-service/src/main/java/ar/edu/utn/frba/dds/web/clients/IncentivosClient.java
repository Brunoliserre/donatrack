package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.*;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class IncentivosClient {
    private final RestClient http;

    public IncentivosClient(ApiClientFactory factory, @Value("${web.apis.incentivos}") String url) {
        http = factory.create(url);
    }

    public Metricas metricas(long id) {
        return ApiCalls.execute("Incentivos", () -> http.get().uri("/donantes/{id}/metricas", id)
                .retrieve().body(Metricas.class));
    }

    public RankingMensual ranking(String periodo) {
        return ApiCalls.execute("Incentivos", () -> http.get().uri("/rankings/mensual?periodo={p}", periodo)
                .retrieve().body(RankingMensual.class));
    }

    public List<Mision> misiones(long id) {
        return ApiCalls.execute("Incentivos", () -> {
            var result = http.get().uri("/donantes/{id}/misiones", id).retrieve().body(Mision[].class);
            return result == null ? List.of() : Arrays.asList(result);
        });
    }

    public List<Insignia> insignias(long id) {
        return ApiCalls.execute("Incentivos", () -> {
            var result = http.get().uri("/donantes/{id}/insignias", id).retrieve().body(Insignia[].class);
            return result == null ? List.of() : Arrays.asList(result);
        });
    }
}
