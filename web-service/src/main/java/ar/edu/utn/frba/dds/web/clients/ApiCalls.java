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
            String motivo = motivo(exception);
            throw new ApiException(motivo != null ? motivo : service + " rechazó la solicitud (HTTP "
                    + exception.getStatusCode().value() + "). No se confirmó la operación.",
                    exception.getStatusCode().value(), exception);
        } catch (RestClientException exception) {
            //
            throw new ApiException("No se pudo completar la comunicación. Si estabas guardando, consultá el listado antes de reintentar.", exception);
        }
    }

    /** El campo "error" del cuerpo (así responden los servicios sus rechazos), si es un texto breve. */
    private static String motivo(RestClientResponseException exception) {
        var matcher = MOTIVO.matcher(exception.getResponseBodyAsString());
        if (!matcher.find()) return null;
        String motivo = matcher.group(1).replace("\\\"", "\"").replace("\\n", " ").strip();
        // La respuesta de error por defecto de Spring también trae "error", pero es la frase del código ("Bad Request").
        var status = org.springframework.http.HttpStatus.resolve(exception.getStatusCode().value());
        boolean generico = status != null && status.getReasonPhrase().equalsIgnoreCase(motivo);
        return motivo.isEmpty() || motivo.length() > 300 || generico ? null : motivo;
    }

    private static final java.util.regex.Pattern MOTIVO =
            java.util.regex.Pattern.compile("\"error\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
}
