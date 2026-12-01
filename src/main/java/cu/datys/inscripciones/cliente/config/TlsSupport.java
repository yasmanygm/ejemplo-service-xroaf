package cu.datys.inscripciones.cliente.config;

import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.X509Certificate;

/**
 * Construye el contexto TLS hacia el destino según la configuración:
 * autoaceptar certificados (trust-all, sin verificar hostname), truststore
 * propio, o el de la JVM por defecto; y keystore cliente (mTLS) si está
 * configurado. Las contraseñas nunca se registran ni se exponen.
 */
public final class TlsSupport {

    private TlsSupport() {
    }

    /** Contexto SSL con keystore cliente y truststore/autoaceptar según la configuración. */
    public static SSLContext crearContexto(ApiProperties.Tls tls) {
        try {
            KeyManager[] keyManagers = tls.keyStore() == null
                    ? null
                    : keyManagers(cargar(tls.keyStore(), tls.keyStorePassword(), tls.keyStoreType(),
                            "keystore cliente"), tls.keyStorePassword());
            TrustManager[] trustManagers;
            if (tls.autoAcceptCertificates()) {
                trustManagers = new TrustManager[]{trustAll()};
            } else if (tls.trustStore() != null) {
                trustManagers = trustManagers(cargar(tls.trustStore(), tls.trustStorePassword(),
                        tls.trustStoreType(), "truststore"));
            } else {
                trustManagers = null; // el de la JVM por defecto
            }
            SSLContext contexto = SSLContext.getInstance("TLS");
            contexto.init(keyManagers, trustManagers, null);
            return contexto;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo preparar el TLS: " + e.getMessage(), e);
        }
    }

    /**
     * Parámetros SSL: con autoaceptar se desactiva la verificación de
     * hostname (equivalente a {@code curl -k}); en el resto de casos se usan
     * los de la JVM (null).
     */
    public static SSLParameters parametros(ApiProperties.Tls tls) {
        if (!tls.autoAcceptCertificates()) {
            return null;
        }
        SSLParameters parametros = new SSLParameters();
        parametros.setEndpointIdentificationAlgorithm(null);
        return parametros;
    }

    /** Trust manager que acepta cualquier certificado (solo laboratorio). */
    public static X509TrustManager trustAll() {
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
                // Autoaceptar: no se valida la cadena.
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
                // Autoaceptar: no se valida la cadena.
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
    }

    private static KeyStore cargar(String ruta, String password, String tipo, String que) {
        Path path = Path.of(ruta);
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("No existe el fichero del " + que + ": " + ruta);
        }
        try (InputStream in = Files.newInputStream(path)) {
            KeyStore store = KeyStore.getInstance(tipo);
            store.load(in, password.toCharArray());
            return store;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo cargar el " + que + " (" + ruta + ", tipo " + tipo + "): "
                            + e.getMessage(), e);
        }
    }

    private static KeyManager[] keyManagers(KeyStore store, String password) throws Exception {
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(store, password.toCharArray());
        return factory.getKeyManagers();
    }

    private static TrustManager[] trustManagers(KeyStore store) throws Exception {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(store);
        return factory.getTrustManagers();
    }
}
