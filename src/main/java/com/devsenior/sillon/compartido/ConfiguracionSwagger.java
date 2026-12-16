package com.devsenior.sillon.compartido;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;

/**
 * Configuracion de Swagger / OpenAPI (Fase 11):
 * - Titulo exacto "Sillón API" disponible en /swagger-ui.html.
 * - Esquema Bearer JWT para habilitar el boton Authorize en rutas protegidas.
 * - Etiquetas numeradas de 0 a 9 en el orden de uso de la API.
 */
@Configuration
public class ConfiguracionSwagger {

    public static final String ESQUEMA_SEGURIDAD = "bearerAuth";

    @Bean
    public OpenAPI sillonOpenAPI() {
        SecurityScheme esquemaBearer = new SecurityScheme()
                .name(ESQUEMA_SEGURIDAD)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Pegue aquí el token JWT devuelto por /api/auth/registro o /api/auth/login (sin escribir 'Bearer ').");

        return new OpenAPI()
                .info(new Info()
                        .title("Sillón API")
                        .version("1.0.0")
                        .description("SaaS multi-inquilino de agenda inteligente, pagos con Stripe e IA para barberías y salones de belleza."))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_SEGURIDAD, esquemaBearer))
                .tags(List.of(
                        new Tag().name("0 Público").description("Catálogo público, disponibilidad, reservas en línea y chatbot sin sesión"),
                        new Tag().name("1 Autenticación").description("Registro del salón con su dueño e inicio de sesión"),
                        new Tag().name("2 Mi salón").description("Consulta y configuración del horario del salón autenticado"),
                        new Tag().name("3 Servicios").description("Catálogo de servicios del salón"),
                        new Tag().name("4 Estilistas").description("Equipo de estilistas del salón y límites del plan"),
                        new Tag().name("5 Clientes").description("Directorio de clientes finales del salón"),
                        new Tag().name("6 Agenda").description("Citas, estados y recordatorios con IA"),
                        new Tag().name("7 Pagos").description("Suscripción PRO, paquetes de créditos y webhook de Stripe"),
                        new Tag().name("8 Solicitudes").description("Buzón de solicitudes de contacto escaladas por el chatbot"),
                        new Tag().name("9 Administración").description("Administración global de salones de la plataforma")
                ));
    }
}
