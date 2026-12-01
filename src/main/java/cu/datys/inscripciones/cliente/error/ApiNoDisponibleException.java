package cu.datys.inscripciones.cliente.error;

/**
 * La API de inscripciones no respondió (conexión rechazada, tiempo de
 * espera agotado, etc.). Se traduce a un 502 hacia la consola web.
 */
public class ApiNoDisponibleException extends RuntimeException {

    private final String target;

    public ApiNoDisponibleException(String target, Throwable cause) {
        super("No se pudo conectar con la API de inscripciones en " + target, cause);
        this.target = target;
    }

    public String getTarget() {
        return target;
    }
}
