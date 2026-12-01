package cu.datys.inscripciones.cliente.dto;

/**
 * Configuración efectiva del servicio, tal como quedó tras aplicar los
 * parámetros del comando java sobre los valores por defecto de
 * {@code application.yml}. La consola web la muestra para que se vea a qué
 * URL y rutas reales se está llamando, si el modo X-Road está activo y cómo
 * quedó el TLS. Las contraseñas de los almacenes nunca se incluyen.
 *
 * @param version        versión del servicio en ejecución (la de build.gradle)
 * @param baseUrl        URL base de la API por defecto
 * @param endpoints      rutas resueltas de cada operación (obtener ya con
 *                       el marcador {@code {id}})
 * @param connectTimeout tiempo de espera de conexión (p. ej. {@code 5s})
 * @param readTimeout    tiempo de espera de lectura (p. ej. {@code 15s})
 * @param xRoad          modo X-Road efectivo
 * @param tls            TLS efectivo (sin contraseñas)
 */
public record ConfiguracionRespuesta(
        String version,
        String baseUrl,
        Endpoints endpoints,
        String connectTimeout,
        String readTimeout,
        XRoad xRoad,
        Tls tls) {

    /** Rutas de la API que usa cada operación. */
    public record Endpoints(String registrar, String obtener, String stats, String health) {
    }

    /**
     * Modo X-Road efectivo.
     *
     * @param enabled si el modo X-Road está activo
     * @param client  valor de {@code X-Road-Client} que se envía
     * @param userId  {@code X-Road-UserId} por defecto (la petición puede traer el suyo)
     */
    public record XRoad(boolean enabled, String client, String userId) {
    }

    /**
     * TLS efectivo, sin contraseñas.
     *
     * @param autoAcceptCertificates si se autoaceptan los certificados del servidor
     * @param trustStoreConfigured   si hay truststore configurado
     * @param trustStoreType         tipo del truststore
     * @param keyStoreConfigured     si hay certificado cliente (mTLS) configurado
     * @param keyStoreType           tipo del keystore
     */
    public record Tls(boolean autoAcceptCertificates,
                      boolean trustStoreConfigured, String trustStoreType,
                      boolean keyStoreConfigured, String keyStoreType) {
    }
}
