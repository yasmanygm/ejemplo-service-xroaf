package cu.datys.inscripciones.cliente.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuración de la API de inscripciones que consume este servicio.
 *
 * @param baseUrl        URL base por defecto de la API (ambiente de desarrollo)
 * @param connectTimeout tiempo máximo para abrir la conexión con la API
 * @param readTimeout    tiempo máximo de espera de la respuesta de la API
 */
@ConfigurationProperties(prefix = "inscripciones.api")
public record ApiProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
