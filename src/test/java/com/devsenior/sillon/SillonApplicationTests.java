package com.devsenior.sillon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class SillonApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Test
    @DisplayName("El contexto completo de Spring Boot arranca correctamente")
    void contextLoads() {
    }

    @Test
    @DisplayName("Swagger UI y /v3/api-docs son públicos, tienen título Sillón API, esquema Bearer JWT y las 22 rutas")
    void swaggerOpenApi_documentaLas22RutasYEsquemaBearerJwt() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());

        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode doc = new ObjectMapper().readTree(json);
        assertEquals("Sillón API", doc.path("info").path("title").asString());
        assertEquals("bearer", doc.path("components").path("securitySchemes").path("bearerAuth").path("scheme").asString());
        assertEquals("JWT", doc.path("components").path("securitySchemes").path("bearerAuth").path("bearerFormat").asString());
        assertEquals(10, doc.path("tags").size());
        assertEquals(22, doc.path("paths").size());
        assertTrue(doc.path("paths").has("/api/auth/registro"));
        assertTrue(doc.path("paths").has("/api/salon"));
        assertTrue(doc.path("paths").has("/api/publico/salones/{slug}/chat"));
        assertTrue(doc.path("paths").has("/api/solicitudes"));
        assertTrue(doc.path("paths").has("/api/admin/salones"));
    }
}
