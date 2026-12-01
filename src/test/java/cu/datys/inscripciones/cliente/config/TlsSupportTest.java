package cu.datys.inscripciones.cliente.config;

import org.junit.jupiter.api.Test;

import javax.net.ssl.SSLParameters;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.X509Certificate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * TLS: autoaceptar certificados (trust-all sin verificar hostname),
 * truststore válido e inexistente, y contexto por defecto.
 */
class TlsSupportTest {

    @Test
    void trustAllAceptaCualquierCertificado() {
        assertDoesNotThrow(() -> TlsSupport.trustAll()
                .checkServerTrusted(new X509Certificate[0], "RSA"));
        assertEquals(0, TlsSupport.trustAll().getAcceptedIssuers().length);
    }

    @Test
    void autoAceptarCreaContextoYDesactivaHostname() {
        ApiProperties.Tls tls = new ApiProperties.Tls(true, null, null, null, null, null, null);
        assertNotNull(TlsSupport.crearContexto(tls));
        SSLParameters parametros = TlsSupport.parametros(tls);
        assertNotNull(parametros);
        assertNull(parametros.getEndpointIdentificationAlgorithm());
    }

    @Test
    void truststoreInexistenteFalla() {
        ApiProperties.Tls tls = new ApiProperties.Tls(false, "/no/existe/trust.p12", "x", null,
                null, null, null);
        assertThrows(IllegalStateException.class, () -> TlsSupport.crearContexto(tls));
    }

    @Test
    void truststoreValidoCarga() throws Exception {
        Path store = Files.createTempFile("truststore-prueba", ".p12");
        try {
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            keyStore.load(null, null);
            try (OutputStream out = Files.newOutputStream(store)) {
                keyStore.store(out, "clave".toCharArray());
            }
            ApiProperties.Tls tls = new ApiProperties.Tls(false, store.toString(), "clave", null,
                    null, null, null);
            assertNotNull(TlsSupport.crearContexto(tls));
            assertNull(TlsSupport.parametros(tls));
        } finally {
            Files.deleteIfExists(store);
        }
    }

    @Test
    void contextoPorDefectoSinAlmacenes() {
        ApiProperties.Tls tls = new ApiProperties.Tls(false, null, null, null, null, null, null);
        assertNotNull(TlsSupport.crearContexto(tls));
        assertNull(TlsSupport.parametros(tls));
    }
}
