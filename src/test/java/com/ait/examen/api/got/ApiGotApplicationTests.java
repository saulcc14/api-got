package com.ait.examen.api.got;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de punta a punta (contexto completo, Flyway sobre H2, seguridad real):
 * recorre el flujo que haría un cliente de la API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiGotApplicationTests {

    private static final byte[] PDF = "%PDF-1.4\n% guia de embarque".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13};

    @Autowired
    private MockMvc mockMvc;

    private String bearer;

    @BeforeEach
    void login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"tester\",\"password\":\"tester-pass\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        bearer = "Bearer " + JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    @Test
    void rechazaCredencialesInvalidas() throws Exception {
        mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"tester\",\"password\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void flujoCompletoDeUnaOrden() throws Exception {
        String driverId = idOf(mockMvc.perform(post("/api/v1/drivers").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ana López\",\"licenseNumber\":\"LIC-E2E-1\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        mockMvc.perform(post("/api/v1/drivers").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Otro\",\"licenseNumber\":\"LIC-E2E-1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_LICENSE"));

        mockMvc.perform(get("/api/v1/drivers").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(driverId)));

        String orderId = idOf(mockMvc.perform(post("/api/v1/orders").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"origin\":\"Ciudad de México\",\"destination\":\"Puebla\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn());

        // Sin conductor no puede salir a ruta ni recibir archivos
        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_TRANSIT\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DRIVER_REQUIRED"));

        mockMvc.perform(put("/api/v1/orders/{id}/assignment", orderId).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driverId\":\"" + driverId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driver.id").value(driverId))
                .andExpect(jsonPath("$.assignedAt").isNotEmpty());

        String pdfId = idOf(mockMvc.perform(multipart("/api/v1/orders/{id}/assignment/documents", orderId)
                        .file(new MockMultipartFile("file", "guia.pdf", "application/pdf", PDF))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andReturn());

        mockMvc.perform(multipart("/api/v1/orders/{id}/assignment/images", orderId)
                        .file(new MockMultipartFile("file", "evidencia.png", "image/png", PNG))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("IMAGE"));

        mockMvc.perform(multipart("/api/v1/orders/{id}/assignment/images", orderId)
                        .file(new MockMultipartFile("file", "no-es-imagen.png", "image/png", PDF))
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));

        mockMvc.perform(get("/api/v1/orders/{id}/assignment/files/{fileId}", orderId, pdfId)
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(PDF));

        mockMvc.perform(get("/api/v1/orders/{id}/assignment", orderId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files.length()").value(2));

        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_TRANSIT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"));

        mockMvc.perform(get("/api/v1/orders").header(HttpHeaders.AUTHORIZATION, bearer)
                        .param("status", "IN_TRANSIT")
                        .param("origin", "méxico")
                        .param("createdFrom", "2000-01-01T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(orderId)));

        mockMvc.perform(get("/api/v1/orders").header(HttpHeaders.AUTHORIZATION, bearer)
                        .param("destination", "monterrey"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/orders").header(HttpHeaders.AUTHORIZATION, bearer)
                        .param("sort", "noExiste"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SORT_PROPERTY"));
    }

    private static String idOf(MvcResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }
}
