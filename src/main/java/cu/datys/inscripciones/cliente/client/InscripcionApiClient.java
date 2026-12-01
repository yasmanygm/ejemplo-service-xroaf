package cu.datys.inscripciones.cliente.client;

import cu.datys.inscripciones.cliente.config.ApiProperties;
import cu.datys.inscripciones.cliente.dto.ConfiguracionRespuesta;
import cu.datys.inscripciones.cliente.dto.InscripcionRequest;
import cu.datys.inscripciones.cliente.dto.InscripcionResponse;
import cu.datys.inscripciones.cliente.error.ApiNoDisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

/**
 * Cliente HTTP de la API de inscripciones.
 *
 * <p>Cada método recibe la URL base destino: si viene informada (la consola
 * web la manda en la cabecera {@code X-Target-Api}) se usa esa; si no, se usa
 * la configurada en {@code inscripciones.api.base-url}. Así se puede cambiar
 * de API (desarrollo, producción u otra instancia) sin reiniciar el servicio.
 *
 * <p>Las rutas de cada operación también son configurables
 * ({@code --inscripciones.api.endpoints.*} en el comando java, sobre los
 * valores por defecto de {@code application.yml}, que son los del OpenAPI),
 * para integrar el servicio con una API cuyas rutas difieran sin recompilar.
 * La consola web muestra las URL reales que resultan de esa configuración.
 *
 * <p>En modo X-Road ({@code --inscripciones.api.x-road.enabled=true}) cada
 * llamada lleva las cabeceras del protocolo REST: {@code X-Road-Client}
 * (el subsistema consumidor), {@code X-Road-Id} (UUID nuevo por petición) y
 * {@code X-Road-UserId} si hay usuario (el de la petición manda; si no, el
 * configurado). La respuesta conserva las cabeceras que pone el Security
 * Server proveedor para que la consola las muestre.
 *
 * <p>Los errores HTTP de la API (4xx/5xx) se propagan tal cual para que la
 * consola muestre la respuesta real de la integración; los fallos de conexión
 * y las respuestas ilegibles se convierten en {@link ApiNoDisponibleException}
 * (502).
 */
@Service
public class InscripcionApiClient {

    private static final Logger log = LoggerFactory.getLogger(InscripcionApiClient.class);

    /** Cabecera X-Road con el subsistema consumidor. */
    public static final String XROAD_CLIENT_HEADER = "X-Road-Client";

    /** Cabecera X-Road con el identificador único del mensaje. */
    public static final String XROAD_ID_HEADER = "X-Road-Id";

    /** Cabecera X-Road con el usuario que inició la acción. */
    public static final String XROAD_USER_ID_HEADER = "X-Road-UserId";

    /** Cabecera de respuesta X-Road con el servicio invocado. */
    public static final String XROAD_SERVICE_HEADER = "X-Road-Service";

    /** Cabecera de respuesta X-Road con el hash de la petición. */
    public static final String XROAD_REQUEST_HASH_HEADER = "X-Road-Request-Hash";

    /** Cabecera de respuesta X-Road con el id de la petición en el SS. */
    public static final String XROAD_REQUEST_ID_HEADER = "X-Road-Request-Id";

    /** Cabecera de respuesta X-Road que marca errores dentro de X-Road. */
    public static final String XROAD_ERROR_HEADER = "X-Road-Error";

    private final RestClient.Builder builder;
    private final ApiProperties properties;
    private final String version;
    private final boolean xRoadActivo;
    private final String xRoadClient;
    private final String rutaRegistrar;
    private final String rutaObtener;
    private final String rutaStats;
    private final String rutaHealth;

    public InscripcionApiClient(RestClient.Builder builder, ApiProperties properties,
                                ObjectProvider<BuildProperties> buildProperties) {
        this.builder = builder;
        this.properties = properties;
        this.version = resolverVersion(buildProperties);
        log.info("Versión del servicio: {}", version);
        this.xRoadActivo = properties.xRoad().enabled();
        this.xRoadClient = properties.xRoad().client();
        if (xRoadActivo) {
            log.info("Modo X-Road activo: {}={}", XROAD_CLIENT_HEADER, xRoadClient);
        } else {
            log.info("Modo directo (sin X-Road): las llamadas no llevan cabeceras X-Road");
        }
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

    /** Nuevo X-Road-Id para una llamada, o null en modo directo. */
    public String nuevoIdXRoad() {
        return xRoadActivo ? UUID.randomUUID().toString() : null;
    }

    /**
     * X-Road-UserId efectivo: el que trae la petición (la sesión del
     * operador en GD) manda; si no viene, el configurado por defecto; si
     * tampoco hay, null y la cabecera no se envía. En modo directo, null.
     */
    public String resolverUserId(String userIdEntrante) {
        if (!xRoadActivo) {
            return null;
        }
        if (userIdEntrante != null && !userIdEntrante.isBlank()) {
            return userIdEntrante.trim();
        }
        String porDefecto = properties.xRoad().userId();
        return porDefecto == null || porDefecto.isBlank() ? null : porDefecto;
    }

    /** POST registrar — crea una inscripción (201). */
    public RespuestaApi<InscripcionResponse> registrar(String target, String userId, String xRoadId,
                                                       InscripcionRequest request) {
        String base = resolverBase(target);
        logLlamada("POST", base + rutaRegistrar, xRoadId);
        try {
            ResponseEntity<InscripcionResponse> entidad = cliente(base).post()
                    .uri(rutaRegistrar)
                    .headers(h -> aplicarCabecerasXRoad(h, userId, xRoadId))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toEntity(InscripcionResponse.class);
            return RespuestaApi.de(entidad);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** GET obtener — obtiene una inscripción por su id. */
    public RespuestaApi<InscripcionResponse> obtener(String target, String userId, String xRoadId, long id) {
        String base = resolverBase(target);
        logLlamada("GET", base + rutaObtener.replace("{id}", String.valueOf(id)), xRoadId);
        try {
            ResponseEntity<InscripcionResponse> entidad = cliente(base).get()
                    .uri(rutaObtener, id)
                    .headers(h -> aplicarCabecerasXRoad(h, userId, xRoadId))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .toEntity(InscripcionResponse.class);
            return RespuestaApi.de(entidad);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** GET stats — estadísticas (se devuelve el JSON tal cual). */
    public RespuestaApi<Object> stats(String target, String userId, String xRoadId) {
        String base = resolverBase(target);
        logLlamada("GET", base + rutaStats, xRoadId);
        try {
            ResponseEntity<Object> entidad = cliente(base).get()
                    .uri(rutaStats)
                    .headers(h -> aplicarCabecerasXRoad(h, userId, xRoadId))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .toEntity(Object.class);
            return RespuestaApi.de(entidad);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** GET health — estado de la API (se devuelve el JSON tal cual). */
    public RespuestaApi<Object> health(String target, String userId, String xRoadId) {
        String base = resolverBase(target);
        logLlamada("GET", base + rutaHealth, xRoadId);
        try {
            ResponseEntity<Object> entidad = cliente(base).get()
                    .uri(rutaHealth)
                    .headers(h -> aplicarCabecerasXRoad(h, userId, xRoadId))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .toEntity(Object.class);
            return RespuestaApi.de(entidad);
        } catch (ResourceAccessException | IllegalArgumentException e) {
            throw noDisponible(base, e);
        }
    }

    /** Cabeceras X-Road de la petición saliente (solo en modo X-Road). */
    private void aplicarCabecerasXRoad(HttpHeaders headers, String userId, String xRoadId) {
        if (!xRoadActivo) {
            return;
        }
        headers.set(XROAD_CLIENT_HEADER, xRoadClient);
        headers.set(XROAD_ID_HEADER, xRoadId != null ? xRoadId : UUID.randomUUID().toString());
        String userIdEfectivo = resolverUserId(userId);
        if (userIdEfectivo != null) {
            headers.set(XROAD_USER_ID_HEADER, userIdEfectivo);
        }
    }

    private void logLlamada(String metodo, String url, String xRoadId) {
        if (xRoadActivo && xRoadId != null) {
            log.info("{} {} [{}={}]", metodo, url, XROAD_ID_HEADER, xRoadId);
        } else {
            log.info("{} {}", metodo, url);
        }
    }

    // ---------- URL reales y configuración efectiva (para la consola) ----------

    /** URL completa que se llamará para registrar. */
    public String urlRegistrar(String target) {
        return resolverBase(target) + rutaRegistrar;
    }

    /** URL completa que se llamará para obtener la inscripción indicada. */
    public String urlObtener(String target, long id) {
        return resolverBase(target) + rutaObtener.replace("{id}", String.valueOf(id));
    }

    /** URL completa que se llamará para las estadísticas. */
    public String urlStats(String target) {
        return resolverBase(target) + rutaStats;
    }

    /** URL completa que se llamará para el estado de la API. */
    public String urlHealth(String target) {
        return resolverBase(target) + rutaHealth;
    }

    /**
     * Configuración efectiva: URL base por defecto, rutas resueltas de cada
     * operación y tiempos de espera, tal como quedaron tras aplicar los
     * parámetros del comando java.
     */
    public ConfiguracionRespuesta configuracion() {
        ApiProperties.Tls tls = properties.tls();
        return new ConfiguracionRespuesta(
                version,
                properties.baseUrl(),
                new ConfiguracionRespuesta.Endpoints(rutaRegistrar, rutaObtener, rutaStats, rutaHealth),
                formato(properties.connectTimeout()),
                formato(properties.readTimeout()),
                new ConfiguracionRespuesta.XRoad(xRoadActivo, xRoadClient,
                        properties.xRoad().userId()),
                new ConfiguracionRespuesta.Tls(tls.autoAcceptCertificates(),
                        tls.trustStore() != null, tls.trustStoreType(),
                        tls.keyStore() != null, tls.keyStoreType()));
    }

    /** Versión del servicio en ejecución. */
    public String version() {
        return version;
    }

    /**
     * La versión sale de build-info.properties (generado desde build.gradle);
     * si no está (ejecución desde clases sin empaquetar), del manifiesto del
     * JAR, y en último caso queda como {@code dev}.
     */
    private static String resolverVersion(ObjectProvider<BuildProperties> buildProperties) {
        BuildProperties info = buildProperties.getIfAvailable();
        if (info != null && info.getVersion() != null) {
            return info.getVersion();
        }
        String delManifiesto = InscripcionApiClient.class.getPackage().getImplementationVersion();
        return delManifiesto != null ? delManifiesto : "dev";
    }

    /** Duración legible: 5s, 500ms… */
    private static String formato(Duration duracion) {
        long millis = duracion.toMillis();
        return millis % 1000 == 0 ? (millis / 1000) + "s" : millis + "ms";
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
