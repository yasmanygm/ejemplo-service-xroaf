package cu.datys.inscripciones.cliente.dto;

/**
 * Configuración efectiva del servicio, tal como quedó tras aplicar los
 * parámetros del comando java sobre los valores por defecto de
 * {@code application.yml}. La consola web la muestra para que se vea a qué
 * URL y rutas reales se está llamando.
 *
 * @param version        versión del servicio en ejecución (la de build.gradle)
 * @param baseUrl        URL base de la API por defecto
 * @param endpoints      rutas resueltas de cada operación (obtener ya con
 *                       el marcador {@code {id}})
 * @param connectTimeout tiempo de espera de conexión (p. ej. {@code 5s})
 * @param readTimeout    tiempo de espera de lectura (p. ej. {@code 15s})
 */
public record ConfiguracionRespuesta(
        String version,
        String baseUrl,
        Endpoints endpoints,
        String connectTimeout,
        String readTimeout) {

    /** Rutas de la API que usa cada operación. */
    public record Endpoints(String registrar, String obtener, String stats, String health) {
    }
}
