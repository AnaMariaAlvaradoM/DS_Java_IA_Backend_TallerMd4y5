package com.devsenior.sillon.compartido.configuracion;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ConfiguracionOpenApiTest {

    @Autowired
    private WebApplicationContext context;

    @Test
    void swaggerUiDebeSerAccesibleSinAutenticacion() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void apiDocsDebeExponerTituloEsquemaJwtYEtiquetasOrdenadas() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Sillón API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.tags[0].name").value("0 Público"))
                .andExpect(jsonPath("$.tags[1].name").value("1 Autenticación"))
                .andExpect(jsonPath("$.tags[2].name").value("2 Mi salón"))
                .andExpect(jsonPath("$.tags[3].name").value("3 Servicios"))
                .andExpect(jsonPath("$.tags[4].name").value("4 Estilistas"))
                .andExpect(jsonPath("$.tags[5].name").value("5 Clientes"))
                .andExpect(jsonPath("$.tags[6].name").value("6 Agenda"))
                .andExpect(jsonPath("$.tags[7].name").value("7 Pagos"))
                .andExpect(jsonPath("$.tags[8].name").value("8 Solicitudes"))
                .andExpect(jsonPath("$.tags[9].name").value("9 Administración"))
                .andExpect(jsonPath("$.paths['/api/salon'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/admin/salones'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/pagos/suscripcion'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/publico/salones/{slug}'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/pagos/webhook'].post.security").doesNotExist());
    }
}
