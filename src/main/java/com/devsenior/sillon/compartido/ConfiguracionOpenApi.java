package com.devsenior.sillon.compartido;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;

@Configuration
public class ConfiguracionOpenApi {

    @Bean
    public OpenAPI sillOnOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sillón API")
                        .version("1.0.0")
                        .description("API multi-inquilino para salones de belleza"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .tags(List.of(
                        new Tag().name("0 Público"),
                        new Tag().name("1 Autenticación"),
                        new Tag().name("2 Mi salón"),
                        new Tag().name("3 Servicios"),
                        new Tag().name("4 Estilistas"),
                        new Tag().name("5 Clientes"),
                        new Tag().name("6 Agenda"),
                        new Tag().name("7 Pagos"),
                        new Tag().name("8 Solicitudes"),
                        new Tag().name("9 Administración")));
    }
}
