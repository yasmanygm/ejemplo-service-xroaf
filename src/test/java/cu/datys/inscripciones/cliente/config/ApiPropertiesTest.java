package cu.datys.inscripciones.cliente.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Validación de la configuración X-Road/TLS: el modo X-Road exige un
 * {@code X-Road-Client} válido y autoaceptar certificados es incompatible
 * con el truststore.
 */
class ApiPropertiesTest {

    @Test
    void xRoadActivoSinClienteFalla() {
        assertThrows(IllegalArgumentException.class, () -> new ApiProperties.XRoad(true, "", null));
        assertThrows(IllegalArgumentException.class, () -> new ApiProperties.XRoad(true, null, null));
    }

    @Test
    void xRoadActivoConClienteMalFormadoFalla() {
        assertThrows(IllegalArgumentException.class, () -> new ApiProperties.XRoad(true, "DEV/COM", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ApiProperties.XRoad(true, "DEV/COM/4321/Test Client", null));
    }

    @Test
    void xRoadActivoConClienteValidoPasa() {
        assertEquals("DEV/COM/4321/TestClient",
                new ApiProperties.XRoad(true, "DEV/COM/4321/TestClient", null).client());
        assertEquals("DEV/COM/4321",
                new ApiProperties.XRoad(true, "DEV/COM/4321", null).client());
    }

    @Test
    void autoAceptarYTruststoreSonIncompatibles() {
        assertThrows(IllegalArgumentException.class,
                () -> new ApiProperties.Tls(true, "/tmp/trust.p12", "x", null, null, null, null));
    }

    @Test
    void defectosSinConfiguracion() {
        ApiProperties properties = new ApiProperties(null, null, null, null, null, null);
        assertFalse(properties.xRoad().enabled());
        assertEquals("/api/inscripciones/registrar", properties.endpoints().registrar());
        assertEquals("PKCS12", properties.tls().trustStoreType());
        assertEquals("PKCS12", properties.tls().keyStoreType());
    }
}
