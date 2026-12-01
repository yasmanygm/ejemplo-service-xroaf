package cu.datys.inscripciones.cliente.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce los errores de la integración a respuestas claras para la consola:
 * <ul>
 *   <li>Errores HTTP de la API (4xx/5xx): se devuelve el mismo estado y el
 *       cuerpo de la API, para ver la respuesta real de la integración.</li>
 *   <li>API inalcanzable: 502 con la URL destino y el detalle.</li>
 *   <li>URL destino no válida: 400.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ObjectMapper objectMapper;

    public ApiExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<Object> errorDeLaApi(RestClientResponseException e) {
        log.warn("La API respondió {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
        Object body = parseBody(e.getResponseBodyAsString());
        if (body == null) {
            body = error("La API respondió con un error", e.getStatusCode().value(),
                    e.getResponseBodyAsString());
        }
        return ResponseEntity.status(e.getStatusCode())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    @ExceptionHandler(ApiNoDisponibleException.class)
    public ResponseEntity<Map<String, Object>> apiNoDisponible(ApiNoDisponibleException e) {
        log.warn("API no disponible en {}: {}", e.getTarget(), e.getCause().getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "No se pudo conectar con la API de inscripciones");
        body.put("target", e.getTarget());
        body.put("detail", e.getCause().getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> peticionInvalida(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(error(e.getMessage(), 400, null));
    }

    /** Devuelve el cuerpo como JSON si se puede interpretar; si no, null. */
    private Object parseBody(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(raw);
            return objectMapper.treeToValue(node, Object.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private Map<String, Object> error(String message, int status, String detail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);
        body.put("status", status);
        if (detail != null && !detail.isBlank()) {
            body.put("detail", detail);
        }
        return body;
    }
}
