package com.devsenior.sillon.compartido.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura la documentación OpenAPI/Swagger con esquema de autenticación JWT Bearer.
 */
@Configuration
public class ConfiguracionOpenApi {

    private static final String ESQUEMA_BEARER = "bearerAuth";

    @Bean
    public OpenAPI sillonOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sillón API")
                        .version("1.0.0")
                        .description("API REST multi-inquilino para agenda inteligente de barberías y salones de belleza"))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_BEARER))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_BEARER, new SecurityScheme()
                                .name(ESQUEMA_BEARER)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
