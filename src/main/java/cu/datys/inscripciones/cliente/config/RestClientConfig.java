package cu.datys.inscripciones.cliente.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    /**
     * Builder de RestClient con los tiempos de espera configurados.
     * La URL base se fija en cada llamada, porque la consola web puede
     * cambiar la API destino sin reiniciar el servicio.
     */
    @Bean
    RestClient.Builder restClientBuilder(ApiProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());
        return RestClient.builder().requestFactory(factory);
    }
}
