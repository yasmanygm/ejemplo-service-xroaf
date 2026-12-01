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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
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
 * Modo X-Road: con {@code --inscripciones.api.x-road.enabled=true} las
 * llamadas salen hacia el Security Server consumidor (URL {@code /r1/...})
 * con las cabeceras del protocolo REST ({@code X-Road-Client},
 * {@code X-Road-Id} UUID por petición y {@code X-Road-UserId}), y las
 * cabeceras que devuelve el SS proveedor se pasan a la consola. El
 * {@code X-Road-UserId} de la petición manda sobre el configurado.
 */
@SpringBootTest(properties = {
        "inscripciones.api.x-road.enabled=true",
        "inscripciones.api.x-road.client=DEV/COM/4321/TestClient",
        "inscripciones.api.x-road.user-id=CU00000000000"
})
@AutoConfigureMockMvc
class InscripcionXRoadTest {

    private static final String SS = "http://ss.test:8080/r1/DEV/COM/1234/TestService/inscripciones";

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
    void statsEnviaCabecerasXRoadYDevuelveLasDelSs() throws Exception {
        server.expect(requestTo(SS + "/api/inscripciones/stats"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Road-Client", "DEV/COM/4321/TestClient"))
                .andExpect(header("X-Road-UserId", "CU00000000000"))
                .andExpect(request -> {
                    String id = request.getHeaders().getFirst("X-Road-Id");
                    assertNotNull(id, "debe enviar X-Road-Id");
                    assertTrue(id.matches("[0-9a-f-]{36}"), "X-Road-Id debe ser UUID: " + id);
                })
                .andRespond(withSuccess("{\"total\":5}", MediaType.APPLICATION_JSON)
                        .header("X-Road-Id", "id-del-ss")
                        .header("X-Road-Service", "DEV/COM/1234/TestService/inscripciones")
                        .header("X-Road-Request-Hash", "hash-de-prueba"));

        mockMvc.perform(get("/api/inscripciones/stats").header("X-Target-Api", SS))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Upstream-Url", SS + "/api/inscripciones/stats"))
                .andExpect(header().string("X-Road-Id", "id-del-ss"))
                .andExpect(header().string("X-Road-Service", "DEV/COM/1234/TestService/inscripciones"))
                .andExpect(header().string("X-Road-Request-Hash", "hash-de-prueba"))
                .andExpect(jsonPath("$.total").value(5));

        server.verify();
    }

    @Test
    void elUserIdDeLaPeticionMandaSobreElConfigurado() throws Exception {
        server.expect(requestTo(SS + "/api/inscripciones/stats"))
                .andExpect(header("X-Road-Client", "DEV/COM/4321/TestClient"))
                .andExpect(header("X-Road-UserId", "CU85031234567"))
                .andRespond(withSuccess("{\"total\":1}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/inscripciones/stats")
                        .header("X-Target-Api", SS)
                        .header("X-Road-UserId", "CU85031234567"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Road-Id"))
                .andExpect(jsonPath("$.total").value(1));

        server.verify();
    }

    @Test
    void registrarEnviaXRoadClient() throws Exception {
        server.expect(requestTo(SS + "/api/inscripciones/registrar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Road-Client", "DEV/COM/4321/TestClient"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"id":1,"ciNacido":"26120100001","tomo":12,"folio":31,
                                 "registroCivil":"Plaza de la Revolución","estado":"REGISTRADA",
                                 "estadoNotificacion":"PENDIENTE"}
                                """));

        mockMvc.perform(post("/api/inscripciones/registrar")
                        .header("X-Target-Api", SS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ciPadre\":\"85031234567\",\"ciMadre\":\"90072567890\","
                                + "\"padre\":{\"ci\":\"85031234567\"},\"madre\":{\"ci\":\"90072567890\"},"
                                + "\"nacido\":{\"nombre\":\"Carlos\"}}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-Road-Id"))
                .andExpect(jsonPath("$.id").value(1));

        server.verify();
    }

    @Test
    void configMuestraElModoXRoad() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.2.0"))
                .andExpect(jsonPath("$.xRoad.enabled").value(true))
                .andExpect(jsonPath("$.xRoad.client").value("DEV/COM/4321/TestClient"))
                .andExpect(jsonPath("$.xRoad.userId").value("CU00000000000"))
                .andExpect(jsonPath("$.tls.autoAcceptCertificates").value(false))
                .andExpect(jsonPath("$.tls.keyStoreConfigured").value(false));
    }
}
