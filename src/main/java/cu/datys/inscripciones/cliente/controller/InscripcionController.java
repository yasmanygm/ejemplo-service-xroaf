package cu.datys.inscripciones.cliente.controller;

import cu.datys.inscripciones.cliente.client.InscripcionApiClient;
import cu.datys.inscripciones.cliente.client.RespuestaApi;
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

import java.util.List;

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
 *
 * <p>En modo X-Road, la petición puede traer {@code X-Road-UserId} (el
 * operador de GD que inicia la acción) y se reenvía al Security Server; la
 * respuesta lleva el {@code X-Road-Id} usado y las cabeceras X-Road que
 * devolvió el SS proveedor ({@code X-Road-Service},
 * {@code X-Road-Request-Hash}, {@code X-Road-Request-Id},
 * {@code X-Road-Error}), también en los errores.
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

    /** Atributo de la petición donde queda el X-Road-Id generado. */
    public static final String XROAD_ID_ATTRIBUTE = "xRoadId";

    /** Cabeceras de respuesta X-Road que se pasan a la consola tal cual. */
    public static final List<String> XROAD_RESPONSE_HEADERS = List.of(
            InscripcionApiClient.XROAD_SERVICE_HEADER,
            InscripcionApiClient.XROAD_REQUEST_HASH_HEADER,
            InscripcionApiClient.XROAD_REQUEST_ID_HEADER,
            InscripcionApiClient.XROAD_ERROR_HEADER);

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
            @RequestHeader(value = InscripcionApiClient.XROAD_USER_ID_HEADER, required = false) String userIdHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            @RequestBody InscripcionRequest request,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlRegistrar(target);
        String xRoadId = preparar(httpRequest, url);
        RespuestaApi<InscripcionResponse> respuesta =
                client.registrar(target, client.resolverUserId(userIdHeader), xRoadId, request);
        return respuesta(ResponseEntity.status(HttpStatus.CREATED), url, xRoadId, respuesta)
                .body(respuesta.cuerpo());
    }

    @GetMapping("/inscripciones/{id}")
    public ResponseEntity<InscripcionResponse> obtener(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestHeader(value = InscripcionApiClient.XROAD_USER_ID_HEADER, required = false) String userIdHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            @PathVariable("id") long id,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlObtener(target, id);
        String xRoadId = preparar(httpRequest, url);
        RespuestaApi<InscripcionResponse> respuesta =
                client.obtener(target, client.resolverUserId(userIdHeader), xRoadId, id);
        return respuesta(ResponseEntity.ok(), url, xRoadId, respuesta).body(respuesta.cuerpo());
    }

    @GetMapping("/inscripciones/stats")
    public ResponseEntity<Object> stats(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestHeader(value = InscripcionApiClient.XROAD_USER_ID_HEADER, required = false) String userIdHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlStats(target);
        String xRoadId = preparar(httpRequest, url);
        RespuestaApi<Object> respuesta =
                client.stats(target, client.resolverUserId(userIdHeader), xRoadId);
        return respuesta(ResponseEntity.ok(), url, xRoadId, respuesta).body(respuesta.cuerpo());
    }

    @GetMapping("/health")
    public ResponseEntity<Object> health(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestHeader(value = InscripcionApiClient.XROAD_USER_ID_HEADER, required = false) String userIdHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            HttpServletRequest httpRequest) {
        String target = target(targetHeader, targetParam);
        String url = client.urlHealth(target);
        String xRoadId = preparar(httpRequest, url);
        RespuestaApi<Object> respuesta =
                client.health(target, client.resolverUserId(userIdHeader), xRoadId);
        return respuesta(ResponseEntity.ok(), url, xRoadId, respuesta).body(respuesta.cuerpo());
    }

    /** Deja la URL real y el X-Road-Id como atributos, para el manejador de errores. */
    private String preparar(HttpServletRequest httpRequest, String url) {
        httpRequest.setAttribute(UPSTREAM_URL_ATTRIBUTE, url);
        String xRoadId = client.nuevoIdXRoad();
        if (xRoadId != null) {
            httpRequest.setAttribute(XROAD_ID_ATTRIBUTE, xRoadId);
        }
        return xRoadId;
    }

    /**
     * Añade las cabeceras de trazabilidad: la URL real llamada, las X-Road
     * que devolvió el destino y el X-Road-Id usado (el de la respuesta si
     * vino; si no, el generado).
     */
    private ResponseEntity.BodyBuilder respuesta(ResponseEntity.BodyBuilder builder, String url,
                                                 String xRoadId, RespuestaApi<?> respuesta) {
        if (url != null) {
            builder.header(UPSTREAM_HEADER, url);
        }
        String idRespuesta = null;
        if (respuesta != null) {
            for (String nombre : XROAD_RESPONSE_HEADERS) {
                String valor = respuesta.cabecera(nombre);
                if (valor != null) {
                    builder.header(nombre, valor);
                }
            }
            idRespuesta = respuesta.cabecera(InscripcionApiClient.XROAD_ID_HEADER);
        }
        String idFinal = idRespuesta != null ? idRespuesta : xRoadId;
        if (idFinal != null) {
            builder.header(InscripcionApiClient.XROAD_ID_HEADER, idFinal);
        }
        return builder;
    }

    /** La cabecera manda; el parámetro es la alternativa (útil con curl). */
    private String target(String targetHeader, String targetParam) {
        if (targetHeader != null && !targetHeader.isBlank()) {
            return targetHeader;
        }
        return targetParam;
    }
}
