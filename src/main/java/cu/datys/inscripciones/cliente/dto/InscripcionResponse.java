package cu.datys.inscripciones.cliente.dto;

/**
 * Respuesta de la API al registrar u obtener una inscripción, según el
 * esquema InscripcionResponse.
 */
public record InscripcionResponse(
        Long id,
        String ciNacido,
        Integer tomo,
        Integer folio,
        String registroCivil,
        String estado,
        String estadoNotificacion
) {
}
