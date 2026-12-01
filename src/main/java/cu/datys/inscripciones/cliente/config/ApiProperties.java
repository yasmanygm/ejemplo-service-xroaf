package cu.datys.inscripciones.cliente.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuración de la API de inscripciones que consume este servicio.
 *
 * <p>Todo es configurable sin recompilar, con parámetros del comando java
 * sobre los valores por defecto de {@code application.yml}: la URL base, cada
 * ruta (endpoint), el modo X-Road (cabeceras {@code X-Road-Client},
 * {@code X-Road-Id} y {@code X-Road-UserId}) y el TLS hacia el destino
 * (autoaceptar certificados, truststore y keystore cliente mTLS). Los
 * valores por defecto de las rutas son los del OpenAPI publicado por la API.
 *
 * @param baseUrl        URL base por defecto de la API (en modo X-Road, la
 *                       URL {@code /r1/...} del Security Server consumidor)
 * @param connectTimeout tiempo máximo para abrir la conexión con la API
 * @param readTimeout    tiempo máximo de espera de la respuesta de la API
 * @param endpoints      rutas de la API que se integran
 * @param xRoad          modo X-Road: cabeceras que se envían al SS
 * @param tls            TLS hacia el destino: autoaceptar, truststore, keystore
 */
@ConfigurationProperties(prefix = "inscripciones.api")
public record ApiProperties(String baseUrl, Duration connectTimeout, Duration readTimeout,
                            Endpoints endpoints, XRoad xRoad, Tls tls) {

    /**
     * Rutas de la API de inscripciones. Cada una se puede cambiar con su
     * parámetro; si falta, se usa la del OpenAPI.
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

    /**
     * Modo X-Road. Con {@code enabled=true} cada llamada al destino lleva las
     * cabeceras {@code X-Road-Client} (obligatoria en el protocolo REST),
     * {@code X-Road-Id} (UUID nuevo por petición) y {@code X-Road-UserId} si
     * hay usuario. El {@code client} es el subsistema consumidor:
     * {@code instancia/clase/código[/subsistema]}.
     *
     * @param enabled activa el modo X-Road (defecto: false, modo directo)
     * @param client  valor de {@code X-Road-Client}; obligatorio si está activo
     * @param userId  {@code X-Road-UserId} por defecto (el operador que inicia
     *                la acción); la petición puede traer el suyo y manda ese
     */
    public record XRoad(boolean enabled, String client, String userId) {

        public XRoad {
            client = client == null ? "" : client.trim();
            userId = userId == null ? "" : userId.trim();
            if (enabled) {
                validarCliente(client);
            }
        }

        private static void validarCliente(String client) {
            String[] partes = client.split("/", -1);
            boolean valido = (partes.length == 3 || partes.length == 4)
                    && java.util.Arrays.stream(partes)
                            .allMatch(p -> p.matches("[A-Za-z0-9._-]+"));
            if (!valido) {
                throw new IllegalArgumentException(
                        "X-Road activo pero --inscripciones.api.x-road.client no es válido: '"
                                + client + "' (formato instancia/clase/código[/subsistema], "
                                + "p. ej. INSTANCIA/COM/4321/GD)");
            }
        }
    }

    /**
     * TLS hacia el destino (la API en modo directo o el Security Server en
     * modo X-Road). {@code autoAcceptCertificates} acepta cualquier
     * certificado del servidor sin validar (equivalente a {@code curl -k}):
     * útil en laboratorio, inseguro en producción. Es alternativa al
     * truststore: no pueden ir los dos. El keystore es el certificado cliente
     * (mTLS) que el servicio presenta; autoaceptar no lo sustituye.
     *
     * @param autoAcceptCertificates acepta el certificado del servidor sin validar
     * @param trustStore             ruta del truststore (CA que valida al servidor)
     * @param trustStorePassword     contraseña del truststore (nunca se muestra)
     * @param trustStoreType         tipo del truststore (defecto PKCS12)
     * @param keyStore               ruta del keystore con el certificado cliente
     * @param keyStorePassword       contraseña del keystore (nunca se muestra)
     * @param keyStoreType           tipo del keystore (defecto PKCS12)
     */
    public record Tls(boolean autoAcceptCertificates,
                      String trustStore, String trustStorePassword, String trustStoreType,
                      String keyStore, String keyStorePassword, String keyStoreType) {

        public Tls {
            trustStore = vacioANulo(trustStore);
            keyStore = vacioANulo(keyStore);
            trustStorePassword = trustStorePassword == null ? "" : trustStorePassword;
            keyStorePassword = keyStorePassword == null ? "" : keyStorePassword;
            trustStoreType = tipo(trustStoreType);
            keyStoreType = tipo(keyStoreType);
            if (autoAcceptCertificates && trustStore != null) {
                throw new IllegalArgumentException(
                        "--inscripciones.api.tls.auto-accept-certificates=true y "
                                + "--inscripciones.api.tls.trust-store son alternativas: "
                                + "autoaceptar no valida contra ningún truststore. Elige una.");
            }
        }

        private static String vacioANulo(String valor) {
            return valor == null || valor.isBlank() ? null : valor.trim();
        }

        private static String tipo(String valor) {
            return valor == null || valor.isBlank() ? "PKCS12" : valor.trim();
        }
    }

    public ApiProperties {
        if (endpoints == null) {
            endpoints = new Endpoints(null, null, null, null);
        }
        if (xRoad == null) {
            xRoad = new XRoad(false, null, null);
        }
        if (tls == null) {
            tls = new Tls(false, null, null, null, null, null, null);
        }
    }
}
