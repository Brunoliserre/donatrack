package ar.edu.utn.frba.dds.web.clients;

import java.util.function.Supplier;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

final class ApiCalls {
    private ApiCalls() { }

    static <T> T execute(String service, Supplier<T> call) {
        try {
            return call.get();
        } catch (RestClientResponseException exception) {
            throw new ApiException(service + " rechazó la solicitud (HTTP "
                    + exception.getStatusCode().value() + "). No se confirmó la operación.",
                    exception.getStatusCode().value(), exception);
        } catch (RestClientException exception) {
            //
            throw new ApiException("No se pudo completar la comunicación. Si estabas guardando, consultá el listado antes de reintentar.", exception);
        }
    }
}
