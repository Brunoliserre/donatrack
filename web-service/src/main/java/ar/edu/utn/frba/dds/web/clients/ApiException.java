package ar.edu.utn.frba.dds.web.clients;

public class ApiException extends RuntimeException {
    private final int status;

    public ApiException(String message, Throwable cause) {
        this(message, 0, cause);
    }

    public ApiException(String message, int status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
