# Sillón

Agenda inteligente para barberías y salones de belleza: un SaaS multi-inquilino en Java con reservas en línea, pagos con Stripe, recordatorios y chatbot con IA.
Cada salón es un inquilino: comparten la API y la base de datos, pero nadie ve los datos de otro.

## Producción

- API: https://ds-java-ia-backend-tallermd4y5-ji3g.onrender.com
- Swagger: https://ds-java-ia-backend-tallermd4y5-ji3g.onrender.com/swagger-ui.html

El plan gratuito de Render duerme el servicio: la primera petición puede tardar cerca de un minuto.

## Stack

Java 17 · Spring Boot 4.1 · Maven · Spring Data JPA (MySQL en local, PostgreSQL en Supabase) · Spring Security con JWT y BCrypt · Stripe en modo prueba · Gemini por HTTP con RestClient (con respaldo de Claude) · JUnit 5 y Mockito · Docker y Render · Swagger (springdoc).

## Correrlo en local

1. Enciende MySQL. La base `sillon_db` se crea sola.
2. Copia la plantilla y pon tus valores (usuario y clave de MySQL, llaves de Stripe y de Gemini):
   ```bash
   cp secrets.example.properties secrets.properties
   ```
   `secrets.properties` nunca se sube a Git.
3. Para probar pagos, en otra terminal:
   ```bash
   stripe listen --forward-to localhost:8080/api/pagos/webhook
   ```
   Copia el `whsec_` que imprime en `secrets.properties` y reinicia.
4. Arranca la API:
   ```bash
   ./mvnw spring-boot:run
   ```

Sin llave de Gemini, las rutas de IA responden 503 y no se cobra ningún crédito.

## Cómo verificarlo

- Tests automáticos (JUnit y Mockito, sin llamar a Stripe ni a Gemini): `./mvnw test`.
- Pruebas de la API con Postman: importa la colección de `postman/` y elige el entorno `local` o `produccion`. Corre las carpetas 1 a 6 con el Runner.
- Para el pago, usa la tarjeta de prueba `4242 4242 4242 4242`, cualquier fecha futura y cualquier código.

## Endpoints

| Método y ruta | Rol |
|---|---|
| POST `/api/auth/registro`, POST `/api/auth/login` | Público |
| GET `/api/salon`, PUT `/api/salon/configuracion` | Dueño |
| POST `/api/servicios`, PUT `/api/servicios/{id}` | Dueño |
| GET `/api/servicios` | Dueño y estilista |
| POST `/api/estilistas`, GET `/api/estilistas`, GET `/api/clientes` | Dueño |
| POST `/api/citas`, POST `/api/citas/{id}/recordatorio` | Dueño |
| GET `/api/citas?fecha=`, PATCH `/api/citas/{id}/estado` | Dueño y estilista |
| GET `/api/publico/salones/{slug}` | Público |
| GET `/api/publico/salones/{slug}/disponibilidad` | Público |
| POST `/api/publico/salones/{slug}/reservas` | Público |
| POST `/api/publico/salones/{slug}/chat` | Público |
| GET `/api/solicitudes`, PATCH `/api/solicitudes/{id}/atendida` | Dueño |
| POST `/api/pagos/suscripcion`, POST `/api/pagos/creditos` | Dueño |
| POST `/api/pagos/webhook`, GET `/api/pagos/resultado?estado=` | Público (Stripe) |
| GET `/api/admin/salones` | Administrador |

## Variables de entorno de Render

`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE`, `JWT_SECRETO`, `URL_PUBLICA`, `JAVA_TOOL_OPTIONS`, `STRIPE_CLAVE_SECRETA`, `STRIPE_PRECIO_PRO`, `STRIPE_PRECIO_CREDITOS`, `STRIPE_SECRETO_WEBHOOK`, `GEMINI_LLAVE`.

## Si Sillón tuviera 500 salones
Módulo de agenda y reserva de citas junto con la capa de base de datos (aislamiento multi-tenant + concurrencia)
la IA o el panel de métricas pueden tolerar segundos de latencia o degradarse sin parar el negocio, pero una doble cita o una fuga de datos entre salones rompe la operación diaria en el acto.
## Declaracion
Implementé el backend de Sillón con control de roles, aislamiento entre salones y agenda sin cruces.
Lo más retador fue validar las transiciones de estado de citas y preparar el flujo de pagos/webhook con Stripe.
Para probarlo, levanta el servicio y ejecuta la colección en postman/sillon.postman_collection.json.
