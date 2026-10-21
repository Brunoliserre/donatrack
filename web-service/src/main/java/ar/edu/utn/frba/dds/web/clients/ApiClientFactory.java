package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.security.AccessTokenProvider;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ApiClientFactory {
    private final RestClient.Builder builder;
    private final AccessTokenProvider tokens;
    private final Duration connectTimeout;
    private final Duration readTimeout;

    public ApiClientFactory(RestClient.Builder builder, AccessTokenProvider tokens,
            @Value("${web.apis.connect-timeout}") Duration connectTimeout,
            @Value("${web.apis.read-timeout}") Duration readTimeout) {
        this.builder = builder;
        this.tokens = tokens;
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
    }

    public RestClient create(String baseUrl) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(connectTimeout).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(readTimeout);
        return builder.clone().baseUrl(baseUrl).requestFactory(factory)
                .requestInterceptor((request, body, execution) -> {
                    tokens.accessToken().ifPresent(request.getHeaders()::setBearerAuth);
                    return execution.execute(request, body);
                }).build();
    }
}
