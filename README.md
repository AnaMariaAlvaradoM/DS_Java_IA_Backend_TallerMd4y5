# Sillón

Agenda inteligente para barberías y salones de belleza: un SaaS multi-inquilino en Java con reservas en línea, pagos con Stripe y un asistente con IA. Cada salón configura su horario, servicios y equipo; sus clientes reservan solo en horarios realmente libres y un chatbot responde precios y horarios o escala solicitudes al dueño.

- **URL de producción (Render):** https://ds-java-ia-backend-tallermd4y5-jxnv.onrender.com
- **Documentación Swagger UI:** https://ds-java-ia-backend-tallermd4y5-jxnv.onrender.com/swagger-ui.html

## Stack

- **Lenguaje y framework:** Java 21, Spring Boot 4.1.2, Maven
- **Persistencia:** Spring Data JPA · MySQL 8 (local) y PostgreSQL en Supabase con Session Pooler (producción)
- **Seguridad:** Spring Security stateless, JWT (`jjwt`) y contraseñas con BCrypt
- **Documentación:** Swagger / OpenAPI 3 (`springdoc-openapi-starter-webmvc-ui` 3.x)
- **Pagos:** Stripe en modo prueba (`stripe-java`: Checkout Sessions, suscripciones, pagos únicos y webhooks firmados e idempotentes)
- **Inteligencia Artificial:** Gemini por HTTP con `RestClient`, fallback hacia proveedor secundario, prompts en archivos y control atómico de créditos
- **Pruebas:** JUnit 5 + Mockito con reloj fijo (`America/Bogota`) y colección automatizada de Postman
- **Despliegue:** Docker (construcción en dos etapas) + Render + Supabase

## Cómo correrlo en local

**Requisitos:** Java 21, MySQL encendido en el puerto `3306`, cuenta de Stripe en modo prueba, Stripe CLI y llave de Gemini (Google AI Studio).

1. Clona el repositorio (el `pom.xml` vive en la raíz).
2. Copia `secrets.example.properties` a `secrets.properties` en la raíz (ignorado por Git) y completa tus valores de prueba: clave secreta de Stripe, ids de los dos precios, secreto del webhook, llave de Gemini y secreto de JWT (mínimo 32 caracteres).
3. La aplicación crea automáticamente la base `sillon_db` en tu MySQL local al iniciar.
4. En una terminal aparte, inicia el reenvío local de webhooks de Stripe:
   ```powershell
   stripe listen --events "checkout.session.completed,customer.subscription.deleted" --forward-to http://localhost:8080/api/pagos/webhook
   ```
   Copia el secreto `whsec_...` impreso por la consola en `STRIPE_SECRETO_WEBHOOK` dentro de `secrets.properties`.
5. Arranca el backend:
   ```powershell
   ./mvnw spring-boot:run
   ```
6. Abre Swagger UI en local: http://localhost:8080/swagger-ui.html
7. Para ejecutar la suite de pruebas automáticas JUnit:
   ```powershell
   ./mvnw test
   ```

## Cómo verificarlo (Postman o Bruno)

En la carpeta `postman/` se encuentran la colección `sillon.postman_collection.json` (7 carpetas y 61 peticiones con aserciones automáticas `pm.test`) y los entornos `local.postman_environment.json` y `produccion.postman_environment.json` (cada uno únicamente con la variable `baseUrl`):

1. **Importar:** En **Postman** (o en **Bruno** mediante *Import Collection → Postman Collection* e *Import Environment*), importa `postman/sillon.postman_collection.json` y los dos entornos de `postman/`.
2. **Ejecución automática (Carpetas 1 a 6 en local):** Selecciona el entorno **`local`**, abre el **Collection Runner** (*Run collection*), marca las carpetas **`1` a `6`** en orden y presiona **Run**. La primera petición genera un sufijo único con la hora actual y calcula fechas futuras hábiles y el próximo domingo, encadenando tokens e IDs sin intervención manual. Todas las pruebas quedan en verde.
3. **Ejecución contra producción (Render):** Cambia el entorno activo a **`produccion`** (teniendo en cuenta que en el plan gratuito de Render la primera petición puede tardar ~50 segundos mientras despierta el contenedor) y corre nuevamente las carpetas **`1` a `6`**.
4. **Carpeta `7. Después de pagar (manual)`:** Toma la `urlPago` devuelta por la petición `47. Crear pago del plan PRO` (guardada en la variable `urlPagoPro` e impresa en la consola de Postman), ábrela en el navegador y completa el pago con la tarjeta de prueba **`4242 4242 4242 4242`** (cualquier fecha futura y cualquier CVC de 3 dígitos; para probar rechazo usa `4000 0000 0000 0002`). Una vez procesado el webhook, ejecuta la **Carpeta 7** para comprobar que el salón pasó a `PRO` con más de 300 créditos y ya permite crear el tercer estilista (`201`).

## Endpoints

| Método y ruta | Acceso | Etiqueta Swagger | Descripción |
|---|---|---|---|
| `GET /api/publico/salones/{slug}` | Público | `0 Público` | Catálogo público del salón (sin correos) |
| `GET /api/publico/salones/{slug}/disponibilidad` | Público | `0 Público` | Horarios libres calculados por Java |
| `POST /api/publico/salones/{slug}/reservas` | Público | `0 Público` | Reserva en línea (`PENDIENTE`, `EN_LINEA`) |
| `POST /api/publico/salones/{slug}/chat` | Público | `0 Público` | Chatbot del salón con regla anti-promesas (1 crédito) |
| `POST /api/auth/registro` | Público | `1 Autenticación` | Registra salón (`GRATIS`, 10 créditos) y dueño |
| `POST /api/auth/login` | Público | `1 Autenticación` | Inicia sesión y emite token Bearer JWT |
| `GET /api/salon` | `DUENO` | `2 Mi salón` | Datos, plan, créditos y configuración de mi salón |
| `PUT /api/salon/configuracion` | `DUENO` | `2 Mi salón` | Actualiza horario e intervalo de agenda |
| `POST /api/servicios` | `DUENO` | `3 Servicios` | Crea un servicio en el catálogo |
| `GET /api/servicios` | `DUENO`, `ESTILISTA` | `3 Servicios` | Lista los servicios del salón |
| `PUT /api/servicios/{id}` | `DUENO` | `3 Servicios` | Edita un servicio del salón |
| `POST /api/estilistas` | `DUENO` | `4 Estilistas` | Crea un estilista verificando límite del plan |
| `GET /api/estilistas` | `DUENO` | `4 Estilistas` | Lista los estilistas del salón |
| `GET /api/clientes` | `DUENO` | `5 Clientes` | Lista los clientes del salón |
| `POST /api/citas` | `DUENO` | `6 Agenda` | Crea una cita desde el salón (`CONFIRMADA`) |
| `GET /api/citas?fecha=` | `DUENO`, `ESTILISTA` | `6 Agenda` | Agenda del día (estilista solo ve las suyas) |
| `PATCH /api/citas/{id}/estado` | `DUENO`, `ESTILISTA` | `6 Agenda` | Cambia el estado según la máquina de transiciones |
| `POST /api/citas/{id}/recordatorio` | `DUENO` | `6 Agenda` | Borrador de recordatorio con IA y datos verificados |
| `POST /api/pagos/suscripcion` | `DUENO` | `7 Pagos` | Crea sesión de Stripe Checkout para plan `PRO` |
| `POST /api/pagos/creditos` | `DUENO` | `7 Pagos` | Crea sesión de Stripe Checkout para +200 créditos |
| `POST /api/pagos/webhook` | Stripe | `7 Pagos` | Webhook verificado con `Stripe-Signature` e idempotente |
| `GET /api/pagos/resultado?estado=` | Público | `7 Pagos` | Página pública de retorno tras Stripe Checkout |
| `GET /api/solicitudes` | `DUENO` | `8 Solicitudes` | Buzón de solicitudes escaladas por el chatbot |
| `PATCH /api/solicitudes/{id}/atendida` | `DUENO` | `8 Solicitudes` | Marca una solicitud como `ATENDIDA` |
| `GET /api/admin/salones` | `ADMIN` | `9 Administración` | Lista todos los salones registrados en la plataforma |

Todos los errores (incluidos `401` y `403`) responden con el objeto estándar de cuatro campos: `codigo`, `error`, `mensaje` y `fecha`.

## Variables de entorno en Render

Solo se documentan los nombres; los valores reales nunca se escriben en el repositorio:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRETO`
- `URL_PUBLICA`
- `STRIPE_CLAVE_SECRETA`
- `STRIPE_PRECIO_PRO`
- `STRIPE_PRECIO_CREDITOS`
- `STRIPE_SECRETO_WEBHOOK`
- `GEMINI_LLAVE`

*(Las propiedades `STRIPE_URL_API` y `SILLON_IA_OPENAI_URL` no se configuran en Render para que usen sus direcciones reales por defecto; únicamente el calificador automático las sobrescribe hacia sus simuladores).*

## Documentación del proyecto

- `SPEC.md`: problema, reglas de negocio y contrato completo de la API.
- `AGENTS.md`: reglas arquitectónicas y restricciones para el desarrollo asistido por IA.
- `BITACORA-IA.md`: bitácora auditable de decisiones, revisiones y correcciones sobre código generado con IA.

## Reflexión de arquitectura: ¿Qué cuidaría primero si Sillón tuviera 500 salones?

Si Sillón escalara a 500 salones activos simultáneamente, cuidaría primero **la concurrencia en el agendamiento y el aislamiento del consumo de recursos externos (conexiones de base de datos y llamadas HTTP a la IA)**. En horas pico, decenas de clientes podrían intentar reservar el mismo bloque horario de un estilista al mismo tiempo, por lo que reforzaría la detección de cruces con bloqueo pesimista o restricciones de exclusión a nivel de base de datos e índices compuestos sobre `(salon_id, estilista_id, inicio, fin)`. En paralelo, mantendría estrictamente las llamadas a Gemini fuera de `@Transactional` con *timeouts* cortos, *rate limiting* por inquilino y el descuento atómico de créditos (`creditos_ia > 0`), evitando que la latencia de un proveedor externo agote el *pool* de conexiones de HikariCP/Supabase y degrade la agenda de los demás salones.
