package com.devsenior.sillon.compartido;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Swagger UI en /swagger-ui.html. El esquema Bearer JWT habilita el botón Authorize.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI sillonOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sillón API")
                        .version("1.0")
                        .description("Agenda inteligente para barberías y salones de belleza: SaaS multi-inquilino "
                                + "con pagos en Stripe y asistente con IA. Use POST /api/auth/login y pegue el "
                                + "token en Authorize."))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
