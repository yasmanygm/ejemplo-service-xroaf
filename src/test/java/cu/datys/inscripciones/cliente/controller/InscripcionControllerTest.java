package cu.datys.inscripciones.cliente.controller;

import cu.datys.inscripciones.cliente.client.InscripcionApiClient;
import cu.datys.inscripciones.cliente.client.RespuestaApi;
import cu.datys.inscripciones.cliente.dto.ConfiguracionRespuesta;
import cu.datys.inscripciones.cliente.dto.InscripcionResponse;
import cu.datys.inscripciones.cliente.error.ApiNoDisponibleException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientResponseException;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InscripcionController.class)
class InscripcionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InscripcionApiClient client;

    @Test
    void registrarDevuelve201YPasaLaUrlDestinoDeLaCabecera() throws Exception {
        when(client.registrar(eq("http://api.test:8082"), any(), any(), any()))
                .thenReturn(new RespuestaApi<>(new InscripcionResponse(1L, "26120112345", 12, 34,
                        "Plaza de la Revolución", "REGISTRADA", "PENDIENTE"), HttpHeaders.EMPTY));

        mockMvc.perform(post("/api/inscripciones/registrar")
                        .header(InscripcionController.TARGET_HEADER, "http://api.test:8082")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ciPadre":"85031234567","ciMadre":"90072567890",
                                 "padre":{"ci":"85031234567"},"madre":{"ci":"90072567890"},
                                 "nacido":{"nombre":"Carlos"}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ciNacido").value("26120112345"))
                .andExpect(jsonPath("$.estado").value("REGISTRADA"));

        verify(client).registrar(eq("http://api.test:8082"), any(), any(), any());
    }

    @Test
    void obtenerDevuelveLaInscripcion() throws Exception {
        when(client.urlObtener(any(), eq(7L)))
                .thenReturn("http://api.test:8082/api/v2/altas/7");
        when(client.obtener(any(), any(), any(), eq(7L)))
                .thenReturn(new RespuestaApi<>(new InscripcionResponse(7L, "26120112345", 3, 9,
                        "Plaza de la Revolución", "REGISTRADA", "NOTIFICADA"), HttpHeaders.EMPTY));

        mockMvc.perform(get("/api/inscripciones/7"))
                .andExpect(status().isOk())
                .andExpect(header().string(InscripcionController.UPSTREAM_HEADER,
                        "http://api.test:8082/api/v2/altas/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.tomo").value(3));
    }

    @Test
    void obtenerConXRoadPasaElUserIdYDevuelveLasCabecerasDelSs() throws Exception {
        HttpHeaders deXRoad = new HttpHeaders();
        deXRoad.set(InscripcionApiClient.XROAD_SERVICE_HEADER, "DEV/COM/1234/TestService/inscripciones");
        deXRoad.set(InscripcionApiClient.XROAD_REQUEST_HASH_HEADER, "hash-de-prueba");
        when(client.nuevoIdXRoad()).thenReturn("id-prueba-1");
        when(client.resolverUserId("CU85031234567")).thenReturn("CU85031234567");
        when(client.urlObtener(any(), eq(7L)))
                .thenReturn("http://ss.test:8080/r1/DEV/COM/1234/TestService/inscripciones/api/inscripciones/7");
        when(client.obtener(any(), eq("CU85031234567"), eq("id-prueba-1"), eq(7L)))
                .thenReturn(new RespuestaApi<>(new InscripcionResponse(7L, "26120112345", 3, 9,
                        "Plaza de la Revolución", "REGISTRADA", "NOTIFICADA"), deXRoad));

        mockMvc.perform(get("/api/inscripciones/7")
                        .header(InscripcionApiClient.XROAD_USER_ID_HEADER, "CU85031234567"))
                .andExpect(status().isOk())
                .andExpect(header().string(InscripcionApiClient.XROAD_ID_HEADER, "id-prueba-1"))
                .andExpect(header().string(InscripcionApiClient.XROAD_SERVICE_HEADER,
                        "DEV/COM/1234/TestService/inscripciones"))
                .andExpect(header().string(InscripcionApiClient.XROAD_REQUEST_HASH_HEADER, "hash-de-prueba"))
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void elErrorDeLaApiSePropagaConSuEstadoYCuerpo() throws Exception {
        byte[] body = "{\"error\":\"Inscripción no encontrada\"}".getBytes(StandardCharsets.UTF_8);
        HttpHeaders deXRoad = new HttpHeaders();
        deXRoad.set(InscripcionApiClient.XROAD_ERROR_HEADER, "Server.ServerProxy.ServiceFailed");
        when(client.nuevoIdXRoad()).thenReturn("id-prueba-2");
        when(client.urlObtener(any(), eq(99L)))
                .thenReturn("http://api.test:8082/api/v2/altas/99");
        when(client.obtener(any(), any(), any(), eq(99L)))
                .thenThrow(new RestClientResponseException("404 Not Found", HttpStatus.NOT_FOUND,
                        "Not Found", deXRoad, body, StandardCharsets.UTF_8));

        mockMvc.perform(get("/api/inscripciones/99"))
                .andExpect(status().isNotFound())
                .andExpect(header().string(InscripcionController.UPSTREAM_HEADER,
                        "http://api.test:8082/api/v2/altas/99"))
                .andExpect(header().string(InscripcionApiClient.XROAD_ID_HEADER, "id-prueba-2"))
                .andExpect(header().string(InscripcionApiClient.XROAD_ERROR_HEADER,
                        "Server.ServerProxy.ServiceFailed"))
                .andExpect(jsonPath("$.error").value("Inscripción no encontrada"));
    }

    @Test
    void apiInalcanzableDevuelve502() throws Exception {
        when(client.urlHealth(any()))
                .thenReturn("http://api.test:8082/api/v2/estado");
        when(client.health(any(), any(), any()))
                .thenThrow(new ApiNoDisponibleException("http://api.test:8082",
                        new ConnectException("Connection refused")));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isBadGateway())
                .andExpect(header().string(InscripcionController.UPSTREAM_HEADER,
                        "http://api.test:8082/api/v2/estado"))
                .andExpect(jsonPath("$.target").value("http://api.test:8082"));
    }

    @Test
    void configDevuelveLaConfiguracionEfectiva() throws Exception {
        when(client.configuracion()).thenReturn(new ConfiguracionRespuesta(
                "1.2.0",
                "http://api.test:8082",
                new ConfiguracionRespuesta.Endpoints("/api/v2/altas", "/api/v2/altas/{id}",
                        "/api/v2/estadisticas", "/api/v2/estado"),
                "5s", "15s",
                new ConfiguracionRespuesta.XRoad(true, "DEV/COM/4321/TestClient", "CU00000000000"),
                new ConfiguracionRespuesta.Tls(true, false, "PKCS12", true, "PKCS12")));

        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.2.0"))
                .andExpect(jsonPath("$.baseUrl").value("http://api.test:8082"))
                .andExpect(jsonPath("$.endpoints.registrar").value("/api/v2/altas"))
                .andExpect(jsonPath("$.endpoints.obtener").value("/api/v2/altas/{id}"))
                .andExpect(jsonPath("$.endpoints.health").value("/api/v2/estado"))
                .andExpect(jsonPath("$.connectTimeout").value("5s"))
                .andExpect(jsonPath("$.xRoad.enabled").value(true))
                .andExpect(jsonPath("$.xRoad.client").value("DEV/COM/4321/TestClient"))
                .andExpect(jsonPath("$.tls.autoAcceptCertificates").value(true))
                .andExpect(jsonPath("$.tls.keyStoreConfigured").value(true));
    }
}
