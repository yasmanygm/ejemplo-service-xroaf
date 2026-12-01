package cu.datys.inscripciones.cliente;

import cu.datys.inscripciones.cliente.config.ApiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Servicio cliente de la API de inscripciones.
 *
 * <p>Expone los mismos endpoints de la API (registrar, obtener, stats, health)
 * actuando como cliente HTTP de la API real, y sirve una consola web de
 * pruebas en la raíz ({@code /}) para verificar la integración.
 *
 * <p>La URL de la API destino es configurable: por defecto sale de
 * {@code inscripciones.api.base-url} (variable de entorno
 * {@code INSCRIPCIONES_API_URL}) y cada petición puede sobrescribirla con la
 * cabecera {@code X-Target-Api} o el parámetro {@code target}. Así, desde la
 * consola web se puede cambiar de API sin reiniciar el servicio.
 */
@SpringBootApplication
@EnableConfigurationProperties(ApiProperties.class)
public class InscripcionesClienteApplication {

    public static void main(String[] args) {
        SpringApplication.run(InscripcionesClienteApplication.class, args);
    }
}
