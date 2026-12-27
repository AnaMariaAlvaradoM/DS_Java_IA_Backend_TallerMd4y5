package com.devsenior.sillon.compartido;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Documentación de la API en /swagger-ui.html. */
@Configuration
public class SwaggerConfig {

    /** Nombre del esquema: los controladores protegidos lo usan para que Swagger envíe el token. */
    public static final String TOKEN = "bearerAuth";

    @Bean
    public OpenAPI documentacion() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sillón API")
                        .version("1.0")
                        .description("Agenda para barberías y salones de belleza. Inicie sesión, copie el token y "
                                + "péguelo en el botón Authorize."))
                .components(new Components().addSecuritySchemes(TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
