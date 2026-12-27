package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** La documentación que genera springdoc. Necesita MySQL encendido. */
@SpringBootTest
@AutoConfigureMockMvc
class SwaggerTest {

    private static final Set<String> PUBLICAS = Set.of("/api/auth/registro", "/api/auth/login",
            "/api/pagos/webhook", "/api/pagos/resultado");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void documentaLas22RutasConSusEtiquetasEnOrden() throws Exception {
        JsonNode documento = documento();

        assertThat(documento.get("info").get("title").asString()).isEqualTo("Sillón API");
        assertThat(documento.get("paths").size()).isEqualTo(22);
        Set<String> etiquetas = new TreeSet<>();
        for (Map.Entry<String, JsonNode> ruta : documento.get("paths").properties()) {
            for (JsonNode operacion : ruta.getValue()) {
                etiquetas.add(operacion.get("tags").get(0).asString());
            }
        }
        assertThat(List.copyOf(etiquetas)).containsExactly("0 Público", "1 Autenticación", "2 Mi salón",
                "3 Servicios", "4 Estilistas", "5 Clientes", "6 Agenda", "7 Pagos", "8 Solicitudes",
                "9 Administración");
    }

    @Test
    void soloLasRutasPrivadasPidenElToken() throws Exception {
        JsonNode documento = documento();

        JsonNode esquema = documento.get("components").get("securitySchemes").get("bearerAuth");
        assertThat(esquema.get("scheme").asString()).isEqualTo("bearer");
        for (Map.Entry<String, JsonNode> ruta : documento.get("paths").properties()) {
            boolean publica = PUBLICAS.contains(ruta.getKey()) || ruta.getKey().startsWith("/api/publico/");
            for (JsonNode operacion : ruta.getValue()) {
                assertThat(operacion.has("security")).as(ruta.getKey()).isEqualTo(!publica);
                assertThat(operacion.toString()).as(ruta.getKey()).doesNotContain("UsuarioPrincipal");
            }
        }
    }

    @Test
    void detrasDeRenderLaDireccionEsHttps() throws Exception {
        MockHttpServletResponse respuesta = mockMvc.perform(get("/v3/api-docs")
                .header("X-Forwarded-Proto", "https")
                .header("X-Forwarded-Host", "sillon.example.com")).andReturn().getResponse();

        assertThat(objectMapper.readTree(respuesta.getContentAsString()).get("servers").get(0).get("url").asString())
                .isEqualTo("https://sillon.example.com");
    }

    private JsonNode documento() throws Exception {
        MockHttpServletResponse respuesta = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse();
        assertThat(respuesta.getStatus()).isEqualTo(200);
        return objectMapper.readTree(respuesta.getContentAsString());
    }
}
