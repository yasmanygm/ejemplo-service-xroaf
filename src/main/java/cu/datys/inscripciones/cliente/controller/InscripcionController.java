package cu.datys.inscripciones.cliente.controller;

import cu.datys.inscripciones.cliente.client.InscripcionApiClient;
import cu.datys.inscripciones.cliente.dto.ConfiguracionRespuesta;
import cu.datys.inscripciones.cliente.dto.InscripcionRequest;
import cu.datys.inscripciones.cliente.dto.InscripcionResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de este servicio: espejo de la API de inscripciones.
 *
 * <p>Cada petición puede indicar a qué API destino va, con la cabecera
 * {@code X-Target-Api} (la que usa la consola web) o con el parámetro
 * {@code target}. Si no se indica ninguna, se usa la URL configurada en
 * {@code inscripciones.api.base-url}.
 *
 * <p>Cada respuesta lleva la cabecera {@code X-Upstream-Url} con la URL real
 * de la API que se llamó (URL base + ruta configurada por parámetro), para
 * que la consola muestre la llamada verdadera y no la ruta interna de este
 * servicio. La URL también queda como atributo de la petición, para que el
 * manejador de errores la incluya en las respuestas de error.
 */
@RestController
@RequestMapping("/api")
public class InscripcionController {

    /** Cabecera con la URL base de la API destino. */
    public static final String TARGET_HEADER = "X-Target-Api";

    /** Cabecera de respuesta con la URL real de la API que se llamó. */
    public static final String UPSTREAM_HEADER = "X-Upstream-Url";

    /** Atributo de la petición donde queda la URL real llamada. */
    public static final String UPSTREAM_URL_ATTRIBUTE = "upstreamUrl";

    private final InscripcionApiClient client;

    public InscripcionController(InscripcionApiClient client) {
        this.client = client;
    }

    /**
     * Configuración efectiva del servicio: URL base por defecto y rutas de
     * cada operación, tal como quedaron tras aplicar los parámetros del
     * comando java. La consola web la muestra al abrirse.
     */
    @GetMapping("/config")
    public ConfiguracionRespuesta config() {
        return client.configuracion();
    }

    @PostMapping("/inscripciones/registrar")
    public ResponseEntity<InscripcionResponse> registrar(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            @RequestBody InscripcionRequest request,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlRegistrar(target);
        httpRequest.setAttribute(UPSTREAM_URL_ATTRIBUTE, url);
        InscripcionResponse response = client.registrar(target, request);
        return conUrl(ResponseEntity.status(HttpStatus.CREATED), url).body(response);
    }

    @GetMapping("/inscripciones/{id}")
    public ResponseEntity<InscripcionResponse> obtener(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            @PathVariable("id") long id,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlObtener(target, id);
        httpRequest.setAttribute(UPSTREAM_URL_ATTRIBUTE, url);
        return conUrl(ResponseEntity.ok(), url).body(client.obtener(target, id));
    }

    @GetMapping("/inscripciones/stats")
    public ResponseEntity<Object> stats(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlStats(target);
        httpRequest.setAttribute(UPSTREAM_URL_ATTRIBUTE, url);
        return conUrl(ResponseEntity.ok(), url).body(client.stats(target));
    }

    @GetMapping("/health")
    public ResponseEntity<Object> health(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlHealth(target);
        httpRequest.setAttribute(UPSTREAM_URL_ATTRIBUTE, url);
        return conUrl(ResponseEntity.ok(), url).body(client.health(target));
    }

    /** Añade la cabecera con la URL real llamada, si se conoce. */
    private ResponseEntity.BodyBuilder conUrl(ResponseEntity.BodyBuilder builder, String url) {
        return url != null ? builder.header(UPSTREAM_HEADER, url) : builder;
    }

    /** La cabecera manda; el parámetro es la alternativa (útil con curl). */
    private String target(String targetHeader, String targetParam) {
        if (targetHeader != null && !targetHeader.isBlank()) {
            return targetHeader;
        }
        return targetParam;
    }
}
