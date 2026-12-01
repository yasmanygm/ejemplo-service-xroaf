package cu.datys.inscripciones.cliente.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

/**
 * Datos del nacido, según el esquema NacidoRequest de la API.
 *
 * <p>La hora de nacimiento viaja como objeto {@code {hour, minute, second, nano}},
 * tal como la publica el OpenAPI de la API (esquema LocalTime).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NacidoRequest(
        String nombre,
        String sexo,
        String colorPelo,
        String colorPiel,
        LocalDate fechaNacimiento,
        String provincia,
        String municipio,
        Integer secuencial,
        Integer pesoNacer,
        Integer semanasGestacion,
        HoraNacimiento horaNacimiento,
        String tipoEmbarazo,
        Integer numeroMellizo,
        String asistidoPor,
        String direccion,
        String apellido1,
        String apellido2
) {

    /** Hora de nacimiento en el formato objeto que publica la API. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record HoraNacimiento(int hour, int minute, int second, int nano) {
    }
}
