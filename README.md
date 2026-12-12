# Sillón

Agenda inteligente para barberías y salones de belleza: un SaaS multi-inquilino en Java con reservas en línea, pagos con Stripe y asistente con IA.
Cada salón es un inquilino: comparten la API y la base de datos, pero nadie ve los datos de otro.

## Producción

- API: (pendiente de desplegar)
- Swagger: (pendiente de desplegar)/swagger-ui.html

## Stack

Java 17 · Spring Boot 4.1 · Maven · Spring Data JPA (MySQL en local, PostgreSQL en Supabase) · Spring Security con JWT y BCrypt · Stripe (modo prueba) · Gemini por HTTP con RestClient · JUnit 5 y Mockito · Docker y Render · Swagger (springdoc).

## Correrlo en local

1. Enciende MySQL. La base `sillon_db` se crea sola.
2. Copia la plantilla y pon tus valores:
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

## Cómo verificarlo

- Importa en Postman la colección de `postman/` y elige el entorno `local` o `produccion`.
- Corre las carpetas 1 a 6 con el Runner; deben quedar todas las pruebas en verde.
- Para el pago, usa la tarjeta de prueba `4242 4242 4242 4242`, cualquier fecha futura y cualquier código.

## Endpoints

| Método y ruta | Rol |
|---|---|
| POST `/api/auth/registro`, POST `/api/auth/login` | Público |
| GET `/api/salon`, PUT `/api/salon/configuracion` | Dueño |
| POST `/api/servicios`, PUT `/api/servicios/{id}` | Dueño |
| GET `/api/servicios` | Dueño y estilista |
| POST `/api/estilistas`, GET `/api/estilistas`, GET `/api/clientes` | Dueño |
| POST `/api/citas` | Dueño |
| GET `/api/citas?fecha=`, PATCH `/api/citas/{id}/estado` | Dueño y estilista |
| GET `/api/publico/salones/{slug}` | Público |
| GET `/api/publico/salones/{slug}/disponibilidad` | Público |
| POST `/api/publico/salones/{slug}/reservas` | Público |
| POST `/api/pagos/suscripcion`, POST `/api/pagos/creditos` | Dueño |
| POST `/api/pagos/webhook`, GET `/api/pagos/resultado?estado=` | Público (Stripe) |

## Variables de entorno de Render

`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRETO`, `URL_PUBLICA`, `STRIPE_CLAVE_SECRETA`, `STRIPE_PRECIO_PRO`, `STRIPE_PRECIO_CREDITOS`, `STRIPE_SECRETO_WEBHOOK`, `GEMINI_LLAVE`.

## Si Sillón tuviera 500 salones
Módulo de agenda y reserva de citas junto con la capa de base de datos (aislamiento multi-tenant + concurrencia)
la IA o el panel de métricas pueden tolerar segundos de latencia o degradarse sin parar el negocio, pero una doble cita o una fuga de datos entre salones rompe la operación diaria en el acto.