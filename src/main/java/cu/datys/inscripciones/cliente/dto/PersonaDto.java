package cu.datys.inscripciones.cliente.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

/**
 * Datos de una persona (padre o madre), según el esquema PersonaDto de la API.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PersonaDto(
        String ci,
        String nombre,
        String sexo,
        LocalDate fechaNacimiento,
        String colorPelo,
        String colorPiel,
        String provincia,
        String municipio,
        String nucleoId,
        String direccion,
        String apellido1,
        String apellido2
) {
}
