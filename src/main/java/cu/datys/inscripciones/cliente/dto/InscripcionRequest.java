package cu.datys.inscripciones.cliente.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Petición de registro de una inscripción, según el esquema
 * InscripcionRequest de la API.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InscripcionRequest(
        String ciPadre,
        String ciMadre,
        PersonaDto padre,
        PersonaDto madre,
        NacidoRequest nacido
) {
}
