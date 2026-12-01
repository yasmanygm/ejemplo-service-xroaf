package cu.datys.inscripciones.cliente.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuración de la API de inscripciones que consume este servicio.
 *
 * <p>Todo es configurable sin recompilar: la URL base con
 * {@code INSCRIPCIONES_API_URL} y cada ruta (endpoint) con su variable
 * {@code INSCRIPCIONES_ENDPOINT_*}. Los valores por defecto son los del
 * OpenAPI publicado por la API.
 *
 * @param baseUrl        URL base por defecto de la API
 * @param connectTimeout tiempo máximo para abrir la conexión con la API
 * @param readTimeout    tiempo máximo de espera de la respuesta de la API
 * @param endpoints      rutas de la API que se integran
 */
@ConfigurationProperties(prefix = "inscripciones.api")
public record ApiProperties(String baseUrl, Duration connectTimeout, Duration readTimeout,
                            Endpoints endpoints) {

    /**
     * Rutas de la API de inscripciones. Cada una se puede cambiar con su
     * variable de entorno; si falta, se usa la del OpenAPI.
     *
     * @param registrar ruta del registro (POST)
     * @param obtener   ruta de consulta por id (GET); si no trae {@code {id}},
     *                  se le añade {@code /{id}} al final
     * @param stats     ruta de estadísticas (GET)
     * @param health    ruta de estado (GET)
     */
    public record Endpoints(String registrar, String obtener, String stats, String health) {

        public Endpoints {
            registrar = conDefecto(registrar, "/api/inscripciones/registrar");
            obtener = conDefecto(obtener, "/api/inscripciones/{id}");
            stats = conDefecto(stats, "/api/inscripciones/stats");
            health = conDefecto(health, "/api/health");
        }

        private static String conDefecto(String valor, String defecto) {
            if (valor == null || valor.isBlank()) {
                return defecto;
            }
            String ruta = valor.trim();
            if (!ruta.startsWith("/")) {
                ruta = "/" + ruta;
            }
            while (ruta.endsWith("/") && ruta.length() > 1) {
                ruta = ruta.substring(0, ruta.length() - 1);
            }
            return ruta;
        }
    }

    public ApiProperties {
        if (endpoints == null) {
            endpoints = new Endpoints(null, null, null, null);
        }
    }
}
