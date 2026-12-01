# 💈 Sillón · SaaS de agenda para barberías y salones

Sillón es una API **multi-inquilino** donde cada barbería o salón gestiona su equipo,
servicios y agenda, y sus clientes reservan en línea desde un catálogo público con
chatbot de IA. Java 17 + Spring Boot, JWT, Stripe, Gemini y despliegue en Render.

---

## Entorno de producción

| Recurso | URL |
|---|---|
| API (Render) | https://ds-java-ia-backend-tallermd4y5-k6ar.onrender.com |
| Swagger UI | https://ds-java-ia-backend-tallermd4y5-k6ar.onrender.com/swagger-ui.html |
| OpenAPI (JSON) | https://ds-java-ia-backend-tallermd4y5-k6ar.onrender.com/v3/api-docs |
| Base de datos | PostgreSQL en Supabase (session pooler, puerto 5432) |

---

## Stack

| Capa | Tecnología |
|---|---|
| Lenguaje y framework | Java 17, Spring Boot 4.1.2, Maven |
| Seguridad | Spring Security, JWT (jjwt), BCrypt, roles DUENO / ESTILISTA / ADMIN |
| Persistencia | JPA (Hibernate) · MySQL 8 en local · PostgreSQL en producción |
| Documentación | springdoc-openapi 3.x |
| Pagos | Stripe Checkout (suscripción PRO y paquete de créditos) con webhooks firmados |
| IA | Gemini en formato OpenAI por HTTP con `RestClient` (sin SDK), con fallback |
| Infraestructura | Docker multi-etapa, Render (app), Supabase (base de datos) |
| Pruebas | JUnit 5 + Mockito y colección de Postman |

---

## Endpoints

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/auth/registro` | Registra salón y dueño, devuelve JWT |
| POST | `/api/auth/login` | Inicia sesión, devuelve JWT |
| GET | `/api/salon` | Salón del usuario autenticado |
| PUT | `/api/salon/configuracion` | Horario, domingos e intervalo de citas |
| POST | `/api/servicios` | Crea un servicio del salón |
| GET | `/api/servicios` | Lista los servicios del salón |
| PUT | `/api/servicios/{id}` | Edita un servicio |
| POST | `/api/estilistas` | Crea un estilista con sus servicios |
| GET | `/api/estilistas` | Lista los estilistas del salón |
| GET | `/api/clientes` | Clientes del salón (nacen al agendar) |
| POST | `/api/citas` | Crea una cita |
| GET | `/api/citas?fecha=` | Citas del día (hoy por defecto), ordenadas por hora |
| PATCH | `/api/citas/{id}/estado` | Cambia el estado de una cita |
| POST | `/api/citas/{id}/recordatorio` | Recordatorio por IA; usa y descuenta créditos |
| GET | `/api/publico/salones/{slug}` | Catálogo público: horario, servicios y estilistas |
| GET | `/api/publico/salones/{slug}/disponibilidad` | Horarios libres por servicio, estilista y fecha |
| POST | `/api/publico/salones/{slug}/reservas` | Reserva en línea (cita con origen EN_LINEA) |
| POST | `/api/publico/salones/{slug}/chat` | Chatbot de IA; escala al dueño cuando debe |
| GET | `/api/solicitudes` | Solicitudes escaladas por el chatbot |
| PATCH | `/api/solicitudes/{id}/atendida` | Marca una solicitud como atendida |
| POST | `/api/pagos/suscripcion` | Crea sesión de Checkout Stripe (plan PRO) |
| POST | `/api/pagos/creditos` | Crea sesión de Checkout Stripe (créditos de IA) |
| POST | `/api/pagos/webhook` | Webhook firmado de Stripe (recibe el resultado real) |
| GET | `/api/pagos/resultado?estado=` | Mensaje al volver de la pasarela de pago |

---

## Variables de entorno (Render)

Solo los nombres; los valores viven en Render y **nunca** se suben al repositorio.

- `PORT`
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRETO`
- `URL_PUBLICA`
- `STRIPE_CLAVE_SECRETA`, `STRIPE_SECRETO_WEBHOOK`, `STRIPE_PRECIO_PRO`, `STRIPE_PRECIO_CREDITOS`
- `GEMINI_LLAVE`
- `JAVA_TOOL_OPTIONS` (fuerza TLS 1.2: el pooler de Supabase lo exige desde Render)

No se definen en Render `STRIPE_URL_API` ni `SILLON_IA_OPENAI_URL`: usan su valor por
defecto (Stripe real y Gemini real). Solo el calificador local las cambia para apuntar
a sus simuladores.

---

## Correr en local

1. **Requisitos:** Java 17+, MySQL 8 en `localhost:3306` y el wrapper de Maven incluido.
2. **Base de datos:** crea una base (por ejemplo `sillon_db`); Hibernate crea las tablas
   al arrancar (`spring.jpa.hibernate.ddl-auto=update`).
3. **Secretos:**

   ```powershell
   Copy-Item secrets.example.properties secrets.properties
   ```

   Edita `secrets.properties` y llena `spring.datasource.url/username/password`,
   `jwt.secreto`, `url.publica` y los `stripe.*`. Ese archivo está en `.gitignore`
   y **no** se sube a Git.
4. **Stripe CLI** (para recibir webhooks en local):

   ```bash
   stripe listen --forward-to http://localhost:8080/api/pagos/webhook
   ```

   Copia el `whsec_…` que imprime en `stripe.secreto-webhook`.
5. **Arrancar:**

   ```powershell
   .\mvnw spring-boot:run
   ```

   La API queda en `http://localhost:8080`.

---

## Cómo verificarlo

- **Tests:** `.\mvnw test`
- **Colección de Postman:** carpeta `postman/` con las carpetas de los 9 criterios y
  dos entornos: `local` (`http://localhost:8080`) y `produccion`
  (https://ds-java-ia-backend-tallermd4y5-k6ar.onrender.com). Se corre con **Run collection**
  eligiendo el entorno.
- **Pagos:** modo test de Stripe con la tarjeta `4242 4242 4242 4242`, cualquier CVC
  y una fecha futura.
- **Calificador:** cada `git push` actualiza la nota en el Pull Request.

---

## Docker

```bash
docker build -t sillon .
docker run -p 8080:8080 \
  -e PORT=8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/sillon_db \
  -e SPRING_DATASOURCE_USERNAME=usuario \
  -e SPRING_DATASOURCE_PASSWORD=clave \
  -e JWT_SECRETO=al-menos-32-caracteres \
  sillon
```

---

## Si Sillón tuviera 500 salones

Lo primero que cuidaría es el aislamiento entre salones: un solo bug que deje ver
citas de un negocio en el tablero de otro destruye la confianza de todos los clientes.
Después, la agenda: 500 salones significan miles de citas al día, y ahí cualquier
carrera entre reservas se convierte en dobles cupos. Y por último, la escalabilidad
de pagos e IA, que son los dos puntos donde el costo crece más rápido que el tráfico.
