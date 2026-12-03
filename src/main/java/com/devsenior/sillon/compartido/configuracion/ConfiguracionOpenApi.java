package com.devsenior.sillon.compartido.configuracion;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Comparator;
import java.util.List;

/**
 * Configuración de OpenAPI / Swagger UI con título del API, etiquetas ordenadas y esquema JWT Bearer.
 */
@Configuration
public class ConfiguracionOpenApi {

    public static final String ESQUEMA_BEARER = "bearerAuth";

    @Bean
    public OpenAPI openApiSillon() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sillón API")
                        .version("1.0")
                        .description("Backend SaaS multi-inquilino para gestión de salones de belleza"))
                .tags(List.of(
                        new Tag().name("0 Público").description("Catálogo público, disponibilidad, reservas en línea y chatbot"),
                        new Tag().name("1 Autenticación").description("Registro de salón y dueño e inicio de sesión"),
                        new Tag().name("2 Mi salón").description("Consulta y configuración del salón autenticado"),
                        new Tag().name("3 Servicios").description("Catálogo de servicios del salón"),
                        new Tag().name("4 Estilistas").description("Gestión de estilistas del salón"),
                        new Tag().name("5 Clientes").description("Consulta de clientes del salón"),
                        new Tag().name("6 Agenda").description("Gestión de citas y cambios de estado"),
                        new Tag().name("7 Pagos").description("Suscripción PRO, compra de créditos y webhook de Stripe"),
                        new Tag().name("8 Solicitudes").description("Solicitudes de contacto escaladas por el chatbot"),
                        new Tag().name("9 Administración").description("Operaciones globales de administración de la plataforma")
                ))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_BEARER, new SecurityScheme()
                                .name(ESQUEMA_BEARER)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }

    /**
     * Ordena las etiquetas numeradas (0 a 9) después del escaneo de controladores de Springdoc.
     */
    @Bean
    public OpenApiCustomizer ordenEtiquetasOpenApi() {
        return openApi -> {
            if (openApi.getTags() != null) {
                openApi.getTags().sort(Comparator.comparing(Tag::getName));
            }
        };
    }
}
