package cu.datys.inscripciones.cliente.controller;

import cu.datys.inscripciones.cliente.client.InscripcionApiClient;
import cu.datys.inscripciones.cliente.dto.InscripcionRequest;
import cu.datys.inscripciones.cliente.dto.InscripcionResponse;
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

/**
 * Endpoints de este servicio: espejo de la API de inscripciones.
 *
 * <p>Cada petición puede indicar a qué API destino va, con la cabecera
 * {@code X-Target-Api} (la que usa la consola web) o con el parámetro
 * {@code target}. Si no se indica ninguna, se usa la URL configurada en
 * {@code inscripciones.api.base-url}.
 */
@RestController
@RequestMapping("/api")
public class InscripcionController {

    /** Cabecera con la URL base de la API destino. */
    public static final String TARGET_HEADER = "X-Target-Api";

    private final InscripcionApiClient client;

    public InscripcionController(InscripcionApiClient client) {
        this.client = client;
    }

    @PostMapping("/inscripciones/registrar")
    public ResponseEntity<InscripcionResponse> registrar(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            @RequestBody InscripcionRequest request) {
        InscripcionResponse response = client.registrar(target(targetHeader, targetParam), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/inscripciones/{id}")
    public InscripcionResponse obtener(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam,
            @PathVariable("id") long id) {
        return client.obtener(target(targetHeader, targetParam), id);
    }

    @GetMapping("/inscripciones/stats")
    public Object stats(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam) {
        return client.stats(target(targetHeader, targetParam));
    }

    @GetMapping("/health")
    public Object health(
            @RequestHeader(value = TARGET_HEADER, required = false) String targetHeader,
            @RequestParam(value = "target", required = false) String targetParam) {
        return client.health(target(targetHeader, targetParam));
    }

    /** La cabecera manda; el parámetro es la alternativa (útil con curl). */
    private String target(String targetHeader, String targetParam) {
        if (targetHeader != null && !targetHeader.isBlank()) {
            return targetHeader;
        }
        return targetParam;
    }
}
