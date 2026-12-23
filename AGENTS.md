# AGENTS.md · Reglas del agente para Sillón

Este archivo define las reglas obligatorias que cualquier asistente de IA debe seguir al generar o modificar código en el proyecto **Sillón**.

## 1. Stack y restricciones técnicas
- **Lenguaje y framework:** Java 17, Spring Boot 4.1.x, Maven (`pom.xml` en la raíz del repositorio).
- **Base de datos:** Spring Data JPA con MySQL en local (`sillon_db`) y PostgreSQL (Supabase) en producción. `spring.jpa.open-in-view=false`.
- **Configuración:** Usar únicamente `application.properties` (nunca `.yml`, nunca perfiles de Spring). Los secretos viven en `secrets.properties` (ignorado por Git) o en variables de entorno con valor de relleno.
- **Sin Lombok:** Escribir constructores, getters y setters explícitos en entidades y clases de configuración. Usar `record` de Java para DTOs.
- **Sin Spring AI ni SDKs de IA:** Todas las llamadas a proveedores de IA se hacen por HTTP con `RestClient`.
- **Jackson 3 (Spring Boot 4):** `ObjectMapper` vive en `tools.jackson.databind.ObjectMapper`. Las anotaciones como `@JsonProperty` siguen en `com.fasterxml.jackson.annotation`.
- **No agregar dependencias sin preguntar:** No modificar `pom.xml` para añadir librerías nuevas sin aprobación explícita.
- **No modificar `.github/`:** El calificador automático vive ahí.

## 2. Arquitectura y organización por dominios
Paquete base: `com.devsenior.sillon`. Organizar el código por dominios de negocio:
- `compartido`: formato único de error (4 campos), excepciones propias, `@RestControllerAdvice`, bean `Clock`, configuración de Swagger/OpenAPI.
- `seguridad`: `UsuarioPrincipal` (`UserDetails`), servicio JWT, filtro de autenticación, configuración de `SecurityFilterChain`, manejadores 401/403.
- `auth`: registro de salón + dueño, login.
- `salon`: entidad `Salon`, `ConfiguracionSalon` (`@Embeddable`), `Plan`, configuración de horario.
- `usuario`: entidad `Usuario`, `Rol`, estilistas (relación `@ManyToMany` con `Servicio`).
- `servicio`: catálogo de servicios del salón.
- `cliente`: clientes finales del salón (únicos por salón y teléfono).
- `cita`: entidad `Cita`, `EstadoCita`, `OrigenCita`, `ReglasAgenda`, disponibilidad, agenda y recordatorio con IA.
- `publico`: catálogo público, disponibilidad y reservas en línea sin autenticación.
- `pago`: integración con Stripe (`StripeClient` con `STRIPE_URL_API` configurable), sesiones de Checkout, webhook idempotente (`EventoStripe`).
- `chat`: chatbot del salón, regla anti-promesas y `SolicitudContacto`.
- `ia`: interfaz de proveedor, proveedores OpenAI/Gemini y Claude (fallback), configuración tipada (`sillon.ia`), fábrica HTTP, biblioteca de prompts, lector JSON y factura de IA.

## 3. Reglas de arquitectura multi-inquilino (SaaS)
- **Aislamiento estricto por salón:** Toda consulta, lectura, actualización o borrado debe filtrar por el `salonId` extraído del `@AuthenticationPrincipal` (`UsuarioPrincipal`), nunca por un `salonId` enviado en la URL o el cuerpo.
- Si un recurso existe pero pertenece a otro salón, responder `404 Not Found` (no `403`) para no revelar su existencia.
- **Enums:** Guardar siempre con `@Enumerated(EnumType.STRING)` y definir valores sin tildes (`DUENO`, `NO_ASISTIO`, `EN_LINEA`, `SUSCRIPCION_PRO`, etc.).

## 4. Fechas, horas y zona horaria
- **Reloj del proyecto:** Inyectar siempre un bean `Clock` configurado con la zona horaria del negocio (`America/Bogota`). Nunca usar `LocalDate.now()` ni `LocalDateTime.now()` sin el `Clock`.
- Las fechas usan formato `AAAA-MM-DD`, las fechas con hora `AAAA-MM-DDTHH:mm:ss` y las horas `HH:mm` (entrada) / `HH:mm:ss` (salida).

## 5. Inteligencia artificial y prompts
- **Java calcula, la IA redacta:** La disponibilidad, precios, fechas formateadas y datos verificados los calcula Java. La IA solo redacta textos o responde preguntas sobre el catálogo real de la base de datos.
- **Prompts en archivos:** Los prompts viven en `src/main/resources/prompts/` (`recordatorio.txt` y `chatbot.txt`), nunca embebidos en clases Java.
- **Salida JSON obligatoria:** Toda respuesta de la IA se solicita en JSON con claves exactas (`mensaje` para recordatorio; `respuesta` y `escalar` para chatbot) y se valida en Java (si es inválida, `502`).
- **Sin transacciones durante llamadas a IA:** Nunca ejecutar una llamada HTTP a la IA dentro de un método `@Transactional`.
- **Créditos:** Verificar créditos antes de llamar (`402` si es 0) y descontar 1 crédito en BD de forma atómica cuando la IA responde.
- **URL configurable:** La URL del proveedor OpenAI/Gemini debe leerse de `sillon.ia.openai.url` (nunca fija en código).

## 6. Errores y pruebas
- **Formato único de error:** Todas las respuestas de error (incluidas `401` y `403`) devuelven `{ "codigo", "error", "mensaje", "fecha" }`.
- **Nunca modificar un test para que pase:** Si un test falla, analizar si el fallo está en el código o en el test contrastando contra `SPEC.md`.
- **Tests sin contexto completo ni red:** Los tests unitarios de servicios usan JUnit 5, Mockito y un `Clock` fijo; nunca llaman a Stripe ni a Gemini reales.
