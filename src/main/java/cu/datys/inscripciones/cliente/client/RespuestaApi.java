package cu.datys.inscripciones.cliente.client;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

/**
 * Respuesta de la API con sus cabeceras: el cuerpo ya interpretado y las
 * cabeceras que devolvió el destino (en modo X-Road, las que pone el
 * Security Server proveedor: {@code X-Road-Service},
 * {@code X-Road-Request-Hash}, {@code X-Road-Error}…), para que el
 * controlador las pase a la consola.
 *
 * @param cuerpo    cuerpo de la respuesta interpretado
 * @param cabeceras cabeceras de la respuesta del destino
 */
public record RespuestaApi<T>(T cuerpo, HttpHeaders cabeceras) {

    /** Construye la respuesta desde la entidad HTTP recibida. */
    public static <T> RespuestaApi<T> de(ResponseEntity<T> entidad) {
        return new RespuestaApi<>(entidad.getBody(), entidad.getHeaders());
    }

    /** Primera cabecera con ese nombre, o null si no vino. */
    public String cabecera(String nombre) {
        return cabeceras == null ? null : cabeceras.getFirst(nombre);
    }
}
