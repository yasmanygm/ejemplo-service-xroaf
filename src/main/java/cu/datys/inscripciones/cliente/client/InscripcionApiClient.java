package cu.datys.inscripciones.cliente.client;

import cu.datys.inscripciones.cliente.config.ApiProperties;
import cu.datys.inscripciones.cliente.dto.InscripcionRequest;
import cu.datys.inscripciones.cliente.dto.InscripcionResponse;
import cu.datys.inscripciones.cliente.error.ApiNoDisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.URI;

/**
 * Cliente HTTP de la API de inscripciones.
 *
 * <p>Cada método recibe la URL base destino: si viene informada (la consola
 * web la manda en la cabecera {@code X-Target-Api}) se usa esa; si no, se usa
 * la configurada en {@code inscripciones.api.base-url}. Así se puede cambiar
 * de API (desarrollo, producción u otra instancia) sin reiniciar el servicio.
 *
 * <p>Las rutas de cada operación también son configurables
 * ({@code inscripciones.api.endpoints.*}, variables
 * {@code INSCRIPCIONES_ENDPOINT_*}), con los valores del OpenAPI por defecto,
 * para integrar el servicio con una API cuyas rutas difieran sin recompilar.
 *
 * <p>Los errores HTTP de la API (4xx/5xx) se propagan tal cual para que la
 * consola muestre la respuesta real de la integración; los fallos de conexión
 * y las respuestas ilegibles se convierten en {@link ApiNoDisponibleException}
 * (502).
 */
@Service
public class InscripcionApiClient {

    private static final Logger log = LoggerFactory.getLogger(InscripcionApiClient.class);

    private final RestClient.Builder builder;
    private final ApiProperties properties;
    private final String rutaRegistrar;
    private final String rutaObtener;
    private final String rutaStats;
    private final String rutaHealth;

    public InscripcionApiClient(RestClient.Builder builder, ApiProperties properties) {
        this.builder = builder;
        this.properties = properties;
        ApiProperties.Endpoints endpoints = properties.endpoints();
        this.rutaRegistrar = endpoints.registrar();
        this.rutaStats = endpoints.stats();
        this.rutaHealth = endpoints.health();
        // La consulta necesita el marcador {id}; si la ruta configurada no
        // lo trae, se le añade al final (p. ej. /api/inscripciones -> /{id}).
        this.rutaObtener = endpoints.obtener().contains("{id}")
                ? endpoints.obtener()
                : endpoints.obtener() + "/{id}";
        log.info("Endpoints de la API: registrar={}, obtener={}, stats={}, health={}",
                rutaRegistrar, rutaObtener, rutaStats, rutaHealth);
    }

    /** POST registrar — crea una inscripción (201). */
    public InscripcionResponse registrar(String target, InscripcionRequest request) {
        String base = resolverBase(target);
        log.info("POST {}{}", base, rutaRegistrar);
        try {
            return cliente(base).post()
                    .uri(rutaRegistrar)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(InscripcionResponse.class);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** GET obtener — obtiene una inscripción por su id. */
    public InscripcionResponse obtener(String target, long id) {
        String base = resolverBase(target);
        log.info("GET {}{}", base, rutaObtener.replace("{id}", String.valueOf(id)));
        try {
            return cliente(base).get()
                    .uri(rutaObtener, id)
                    .retrieve()
                    .body(InscripcionResponse.class);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** GET stats — estadísticas (se devuelve el JSON tal cual). */
    public Object stats(String target) {
        String base = resolverBase(target);
        log.info("GET {}{}", base, rutaStats);
        try {
            return cliente(base).get()
                    .uri(rutaStats)
                    .retrieve()
                    .body(Object.class);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** GET health — estado de la API (se devuelve el JSON tal cual). */
    public Object health(String target) {
        String base = resolverBase(target);
        log.info("GET {}{}", base, rutaHealth);
        try {
            return cliente(base).get()
                    .uri(rutaHealth)
                    .retrieve()
                    .body(Object.class);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    private RestClient cliente(String base) {
        return builder.baseUrl(base).build();
    }

    /**
     * Fallo de comunicación con la API: sin conexión, tiempo agotado o una
     * respuesta ilegible (p. ej. un código de estado no válido, que el
     * cliente HTTP rechaza con IllegalArgumentException). Todo eso es un
     * fallo de la integración (502), no de la petición recibida.
     */
    private ApiNoDisponibleException noDisponible(String base, RuntimeException e) {
        log.warn("Fallo de comunicación con la API en {}: {}", base, e.toString());
        return new ApiNoDisponibleException(base, e);
    }

    /**
     * Resuelve y valida la URL base destino: la informada en la petición o,
     * en su defecto, la configurada. Quita la barra final si la trae.
     */
    private String resolverBase(String target) {
        String base = (target != null && !target.isBlank()) ? target.trim() : properties.baseUrl();
        URI uri;
        try {
            uri = URI.create(base);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("URL de la API no válida: " + base);
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                || uri.getHost() == null) {
            throw new IllegalArgumentException(
                    "URL de la API no válida: " + base + " (debe ser http://host:puerto)");
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }
}
