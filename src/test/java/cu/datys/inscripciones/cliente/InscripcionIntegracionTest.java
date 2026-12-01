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

import java.net.ConnectException;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integración completa sin red: la API de inscripciones se simula a nivel
 * HTTP con MockRestServiceServer (intercepta las peticiones del RestClient
 * y responde según el contrato), y la consola se ejercita con MockMvc.
 * Verifica el flujo entero: cabecera X-Target-Api, JSON enviado (incluida
 * la horaNacimiento como objeto), respuestas y propagación de errores.
 */
@SpringBootTest
@AutoConfigureMockMvc
class InscripcionIntegracionTest {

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
    void registrarEnviaElJsonCompletoYDevuelve201() throws Exception {
        server.expect(requestTo(API + "/api/inscripciones/registrar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("\"ciPadre\":\"85031234567\"")))
                .andExpect(content().string(containsString("\"horaNacimiento\":{\"hour\":8,\"minute\":35")))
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
                        .content("""
                                {"ciPadre":"85031234567","ciMadre":"90072567890",
                                 "padre":{"ci":"85031234567","nombre":"Juan","apellido1":"Pérez",
                                          "apellido2":"González","sexo":"M","fechaNacimiento":"1985-03-12",
                                          "colorPelo":"Negro","colorPiel":"Blanca","provincia":"La Habana",
                                          "municipio":"Plaza de la Revolución","nucleoId":"N-123",
                                          "direccion":"Calle 23 #456"},
                                 "madre":{"ci":"90072567890","nombre":"María","apellido1":"Rodríguez",
                                          "apellido2":"López","sexo":"F","fechaNacimiento":"1990-07-25",
                                          "colorPelo":"Castaño","colorPiel":"Trigueña","provincia":"La Habana",
                                          "municipio":"Plaza de la Revolución","nucleoId":"N-123",
                                          "direccion":"Calle 23 #456"},
                                 "nacido":{"nombre":"Carlos","apellido1":"Pérez","apellido2":"Rodríguez",
                                           "sexo":"M","colorPelo":"Negro","colorPiel":"Blanca",
                                           "fechaNacimiento":"2026-12-01",
                                           "horaNacimiento":{"hour":8,"minute":35,"second":0,"nano":0},
                                           "provincia":"La Habana","municipio":"Plaza de la Revolución",
                                           "secuencial":1,"pesoNacer":3200,"semanasGestacion":39,
                                           "tipoEmbarazo":"SIMPLE","numeroMellizo":0,
                                           "asistidoPor":"Dra. Ana Martínez","direccion":"Calle 23 #456"}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Upstream-Url", API + "/api/inscripciones/registrar"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ciNacido").value("26120100001"))
                .andExpect(jsonPath("$.estado").value("REGISTRADA"));

        server.verify();
    }

    @Test
    void obtenerPorIdConParametroTarget() throws Exception {
        server.expect(requestTo(API + "/api/inscripciones/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                                {"id":7,"ciNacido":"26120100007","tomo":3,"folio":9,
                                 "registroCivil":"Plaza de la Revolución","estado":"REGISTRADA",
                                 "estadoNotificacion":"NOTIFICADA"}
                                """, MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/inscripciones/7").param("target", API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.tomo").value(3));

        server.verify();
    }

    @Test
    void el404DeLaApiSePropagaConSuCuerpo() throws Exception {
        server.expect(requestTo(API + "/api/inscripciones/999999"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Inscripción no encontrada\"}"));

        mockMvc.perform(get("/api/inscripciones/999999").header("X-Target-Api", API))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Upstream-Url", API + "/api/inscripciones/999999"))
                .andExpect(jsonPath("$.error").value("Inscripción no encontrada"));

        server.verify();
    }

    @Test
    void statsDevuelveElJsonDeLaApiTalCual() throws Exception {
        server.expect(requestTo(API + "/api/inscripciones/stats"))
                .andRespond(withSuccess(
                        "{\"total\":5,\"porEstado\":{\"REGISTRADA\":5},\"porProvincia\":{\"La Habana\":5}}",
                        MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/inscripciones/stats").header("X-Target-Api", API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.porProvincia['La Habana']").value(5));

        server.verify();
    }

    @Test
    void healthDevuelveElEstadoDeLaApi() throws Exception {
        server.expect(requestTo(API + "/api/health"))
                .andRespond(withSuccess("{\"status\":\"UP\"}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/health").header("X-Target-Api", API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        server.verify();
    }

    @Test
    void sinConexionConLaApiDevuelve502() throws Exception {
        server.expect(requestTo(API + "/api/health"))
                .andRespond(withException(new ConnectException("Connection refused")));

        mockMvc.perform(get("/api/health").header("X-Target-Api", API))
                .andExpect(status().isBadGateway())
                .andExpect(header().string("X-Upstream-Url", API + "/api/health"))
                .andExpect(jsonPath("$.target").value(API));

        server.verify();
    }

    @Test
    void urlDestinoNoValidaDevuelve400() throws Exception {
        mockMvc.perform(get("/api/health").header("X-Target-Api", "esto-no-es-una-url"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("no válida")));
    }

    @Test
    void configExponeLosValoresPorDefecto() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.2.0"))
                .andExpect(jsonPath("$.xRoad.enabled").value(false))
                .andExpect(jsonPath("$.tls.autoAcceptCertificates").value(false))
                .andExpect(jsonPath("$.baseUrl").value("http://172.24.36.4:8082"))
                .andExpect(jsonPath("$.endpoints.registrar").value("/api/inscripciones/registrar"))
                .andExpect(jsonPath("$.endpoints.obtener").value("/api/inscripciones/{id}"))
                .andExpect(jsonPath("$.endpoints.stats").value("/api/inscripciones/stats"))
                .andExpect(jsonPath("$.endpoints.health").value("/api/health"))
                .andExpect(jsonPath("$.connectTimeout").value("5s"))
                .andExpect(jsonPath("$.readTimeout").value("15s"));
    }

    @Test
    void laRaizSirveLaConsolaWeb() throws Exception {
        // La raíz responde (página de bienvenida) y el HTML de la consola
        // se sirve como recurso estático con su lógica de X-Target-Api y el
        // panel de configuración efectiva con las URL reales.
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(containsString("X-Target-Api")))
                // Subcadenas ASCII: MockMvc decodifica el recurso estático sin
                // el charset del <meta>, así que no se aserta sobre texto acentuado.
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(containsString("configBox")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(containsString("X-Upstream-Url")));
    }
}
