package cu.datys.inscripciones.cliente;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los endpoints de la API integrada son configurables: con los parámetros
 * --inscripciones.api.endpoints.* del comando java el servicio llama a las
 * rutas configuradas en vez de las del OpenAPI. La ruta de obtener se
 * configura sin {id} a propósito, para verificar que el servicio le añade
 * /{id}. La configuración efectiva se expone en /api/config y cada respuesta
 * lleva la URL real llamada en la cabecera X-Upstream-Url.
 */
@SpringBootTest(properties = {
        "inscripciones.api.endpoints.registrar=/api/v2/altas",
        "inscripciones.api.endpoints.obtener=/api/v2/altas",
        "inscripciones.api.endpoints.stats=/api/v2/estadisticas",
        "inscripciones.api.endpoints.health=/api/v2/estado"
})
@AutoConfigureMockMvc
class InscripcionEndpointsConfigurablesTest {

    private static final String API = "http://api.test:8082";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestClient.Builder builder;

    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        server = MockRestServiceServer.bindTo(builder).build();
    }

    @Test
    void registrarUsaLaRutaConfigurada() throws Exception {
        server.expect(requestTo(API + "/api/v2/altas"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"id":1,"ciNacido":"26120100001","tomo":12,"folio":31,
                                 "registroCivil":"Plaza de la Revolución","estado":"REGISTRADA",
                                 "estadoNotificacion":"PENDIENTE"}
                                """));

        mockMvc.perform(post("/api/inscripciones/registrar")
                        .header("X-Target-Api", API)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ciPadre\":\"85031234567\",\"ciMadre\":\"90072567890\","
                                + "\"padre\":{\"ci\":\"85031234567\"},\"madre\":{\"ci\":\"90072567890\"},"
                                + "\"nacido\":{\"nombre\":\"Carlos\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        server.verify();
    }

    @Test
    void obtenerAnadeElIdALaRutaConfigurada() throws Exception {
        server.expect(requestTo(API + "/api/v2/altas/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                                {"id":7,"ciNacido":"26120100007","tomo":3,"folio":9,
                                 "registroCivil":"Plaza de la Revolución","estado":"REGISTRADA",
                                 "estadoNotificacion":"NOTIFICADA"}
                                """, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/inscripciones/7").header("X-Target-Api", API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        server.verify();
    }

    @Test
    void statsUsaLaRutaConfigurada() throws Exception {
        server.expect(requestTo(API + "/api/v2/estadisticas"))
                .andRespond(withSuccess("{\"total\":5}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/inscripciones/stats").header("X-Target-Api", API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(5));

        server.verify();
    }

    @Test
    void healthUsaLaRutaConfigurada() throws Exception {
        server.expect(requestTo(API + "/api/v2/estado"))
                .andRespond(withSuccess("{\"status\":\"UP\"}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/health").header("X-Target-Api", API))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Upstream-Url", API + "/api/v2/estado"))
                .andExpect(jsonPath("$.status").value("UP"));

        server.verify();
    }

    @Test
    void configReflejaLasRutasConfiguradas() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.1.0"))
                .andExpect(jsonPath("$.endpoints.registrar").value("/api/v2/altas"))
                .andExpect(jsonPath("$.endpoints.obtener").value("/api/v2/altas/{id}"))
                .andExpect(jsonPath("$.endpoints.stats").value("/api/v2/estadisticas"))
                .andExpect(jsonPath("$.endpoints.health").value("/api/v2/estado"));
    }
}
