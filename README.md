# Sillón

Sillón es una agenda inteligente para barberías y salones de belleza: un SaaS multi-inquilino donde cada salón configura su horario, sus servicios y su equipo, sus clientes reservan en línea viendo solo horarios realmente libres, y el dueño tiene recordatorios y un asistente con IA. Los pagos del plan PRO y de los créditos de IA se hacen con Stripe en modo prueba.

## Producción

| Qué | URL |
|---|---|
| API en Render | https://ds-java-ia-backend-tallermd4y5-f58d.onrender.com |
| Swagger UI | https://ds-java-ia-backend-tallermd4y5-f58d.onrender.com/swagger-ui.html |
| OpenAPI (JSON) | https://ds-java-ia-backend-tallermd4y5-f58d.onrender.com/v3/api-docs |

Render en plan gratuito "duerme" el servicio cuando no se usa: la primera petición tarda unos segundos mientras despierta.

## Contenido

1. [Stack](#stack)
2. [Organización por dominios](#organización-por-dominios)
3. [Cómo correrlo en local](#cómo-correrlo-en-local)
4. [Cómo verificarlo](#cómo-verificarlo)
5. [Endpoints](#endpoints)
6. [Variables de entorno de Render](#variables-de-entorno-de-render)
7. [Documentos del proyecto](#documentos-del-proyecto)
8. [Si Sillón tuviera 500 salones](#si-sillón-tuviera-500-salones)

## Stack

| Pieza | Tecnología |
|---|---|
| Lenguaje y framework | Java 17, Spring Boot 4.1, Maven (wrapper `mvnw` incluido) |
| Persistencia | Spring Data JPA; MySQL en local y PostgreSQL (Supabase) en producción |
| Seguridad | Spring Security, JWT (jjwt 0.13), contraseñas con BCrypt, roles DUENO, ESTILISTA y ADMIN |
| Documentación | Swagger / OpenAPI con springdoc 3.1 |
| Pagos | Stripe en modo prueba (stripe-java 34): Checkout, suscripción, pago único y webhooks firmados |
| IA | Gemini por HTTP con `RestClient` (formato OpenAI) y un proveedor de respaldo con formato Claude, con fallback |
| Tests | JUnit 5 + Mockito, con reloj fijo |
| Despliegue | Docker (dos etapas) + Render + Supabase |

Sin Lombok, sin Spring AI y sin SDKs de IA: getters y setters explícitos y llamadas a la IA por HTTP.

## Organización por dominios

Paquete base `com.devsenior.sillon`:

| Paquete | Responsabilidad |
|---|---|
| `compartido` | Formato único de error, manejador global, reloj del negocio (America/Bogota) y Swagger |
| `seguridad` | JWT, filtro de autenticación, `UsuarioPrincipal` con el salón y reglas de acceso por rol |
| `auth` | Registro del salón con su dueño y login |
| `salon` | El salón (inquilino), su plan, sus créditos de IA y su configuración |
| `usuario` | Usuarios, roles y estilistas (muchos a muchos con servicios) |
| `servicio` | Catálogo de servicios del salón |
| `cliente` | Clientes finales, únicos por teléfono dentro de cada salón |
| `cita` | Citas, máquina de estados, reglas de agenda, disponibilidad y recordatorio con IA |
| `publico` | Lo que ve el cliente final sin iniciar sesión |
| `pago` | Sesiones de pago y webhook idempotente de Stripe |
| `chat` | Chatbot del salón y solicitudes de contacto |
| `ia` | Proveedores de IA, fallback, prompts, lectura de JSON y factura |
| `admin` | Listado de salones para el equipo de Sillón |

## Cómo correrlo en local

### Requisitos

JDK 17 o superior, MySQL 8 corriendo y, para probar pagos, la [Stripe CLI](https://docs.stripe.com/stripe-cli). No hace falta instalar Maven.

### Pasos

1. Clonar el fork y entrar a la carpeta:

   ```bash
   git clone https://github.com/arturolopezsimental81-glitch/DS_Java_IA_Backend_TallerMd4y5.git
   cd DS_Java_IA_Backend_TallerMd4y5
   ```

2. Copiar la plantilla de secretos y completar los valores reales (el archivo está en `.gitignore`, nunca se sube):

   ```bash
   cp secrets.example.properties secrets.properties
   ```

   | Propiedad | De dónde sale |
   |---|---|
   | `spring.datasource.password` | La contraseña de tu MySQL local (usuario `root` por defecto) |
   | `sillon.jwt.secreto` | Un texto aleatorio de 32 caracteres o más |
   | `sillon.stripe.clave-secreta` | Dashboard de Stripe (modo prueba) → Desarrolladores → clave secreta |
   | `sillon.stripe.precio-pro` / `sillon.stripe.precio-creditos` | Ids `price_…` de los productos "Sillón PRO" (15 USD mensual) y "Paquete de 200 créditos de IA" (5 USD único) |
   | `sillon.stripe.secreto-webhook` | El `whsec_…` que imprime `stripe listen` (paso 4) |
   | `sillon.ia.openai.llave` | Llave de Gemini de Google AI Studio (plan gratuito) |

   La aplicación arranca aunque `secrets.properties` no exista: cada secreto tiene un valor de relleno.

3. Iniciar la aplicación. La base `sillon_db` se crea sola y Hibernate crea las tablas:

   ```bash
   .\mvnw.cmd spring-boot:run    # Windows
   ./mvnw spring-boot:run        # macOS / Linux
   ```

4. En otra terminal, reenviar los webhooks de Stripe a la API local, copiar el `whsec_…` que imprime en `secrets.properties` y reiniciar la aplicación:

   ```bash
   stripe listen --forward-to localhost:8080/api/pagos/webhook
   ```

5. Abrir Swagger UI en <http://localhost:8080/swagger-ui.html>.

### Tests

```bash
.\mvnw.cmd test    # Windows
./mvnw test        # macOS / Linux
```

Los tests de los servicios no levantan Spring: usan Mockito y un reloj fijo, y ninguno llama a Gemini ni a Stripe (el webhook se prueba con firmas HMAC calculadas en el test). El único test que levanta el contexto completo necesita MySQL encendido.

### Docker

```bash
docker build -t sillon .
docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/sillon_db?createDatabaseIfNotExist=true sillon
```

### El primer ADMIN

Se registra una cuenta normal y se cambia su rol en la base de datos:

```sql
UPDATE usuarios SET rol = 'ADMIN' WHERE email = 'correo-del-admin@ejemplo.com';
```

## Cómo verificarlo

La evidencia es ejecutable: no hay pantallazos.

1. Importar en Postman `postman/sillon.postman_collection.json` y los dos entornos, `postman/local.postman_environment.json` y `postman/produccion.postman_environment.json` (cada uno con una sola variable: `baseUrl`).
2. Clic derecho sobre la colección → **Run collection**, seleccionar las carpetas **1 a 6** y el entorno **local**. Todas las pruebas deben quedar en verde. Luego repetir con el entorno **produccion** contra Render.
3. La carpeta **7. Después de pagar (manual)** se corre después de pagar: abrir la `urlPago` que guarda la petición "Crear pago del plan PRO" y pagar con la tarjeta de prueba **4242 4242 4242 4242**, cualquier fecha futura y cualquier código de 3 dígitos. El salón queda en PRO con 300 créditos más y ya puede tener un tercer estilista.

La colección no necesita nada a mano: la primera petición guarda un sufijo con la hora actual para que los correos no se repitan, y calcula las fechas (un día de lunes a sábado al menos 2 días adelante, el próximo domingo y una fecha pasada).

Además, el calificador automático del repositorio oficial compila el proyecto, corre los tests, arranca la API con simuladores de Stripe y de la IA, corre la colección oficial y prueba la URL de Render en cada push.

## Endpoints

Todas las rutas que no son públicas reciben el token en la cabecera `Authorization: Bearer <token>`. Todos los errores responden con `codigo`, `error`, `mensaje` y `fecha`.

| Método | Ruta | Quién | Respuestas |
|---|---|---|---|
| POST | `/api/auth/registro` | Público | 201 · 400 · 409 |
| POST | `/api/auth/login` | Público | 200 · 401 |
| GET | `/api/salon` | DUENO | 200 |
| PUT | `/api/salon/configuracion` | DUENO | 200 · 400 · 409 |
| POST | `/api/servicios` | DUENO | 201 · 400 |
| GET | `/api/servicios` | DUENO, ESTILISTA | 200 |
| PUT | `/api/servicios/{id}` | DUENO | 200 · 400 · 404 |
| POST | `/api/estilistas` | DUENO | 201 · 400 · 402 · 404 · 409 |
| GET | `/api/estilistas` | DUENO | 200 |
| GET | `/api/clientes` | DUENO | 200 |
| POST | `/api/citas` | DUENO | 201 · 400 · 404 · 409 |
| GET | `/api/citas?fecha=` | DUENO, ESTILISTA (solo las suyas) | 200 |
| PATCH | `/api/citas/{id}/estado` | DUENO, ESTILISTA | 200 · 400 · 403 · 404 · 409 |
| POST | `/api/citas/{id}/recordatorio` | DUENO | 200 · 402 · 404 · 409 · 502 · 503 |
| GET | `/api/publico/salones/{slug}` | Público | 200 · 404 |
| GET | `/api/publico/salones/{slug}/disponibilidad?servicioId=&estilistaId=&fecha=` | Público | 200 · 400 · 404 · 409 |
| POST | `/api/publico/salones/{slug}/reservas` | Público | 201 · 400 · 404 · 409 |
| POST | `/api/publico/salones/{slug}/chat` | Público | 200 · 400 · 402 · 404 · 502 · 503 |
| GET | `/api/solicitudes` | DUENO | 200 |
| PATCH | `/api/solicitudes/{id}/atendida` | DUENO | 200 · 404 · 409 |
| POST | `/api/pagos/suscripcion` | DUENO | 200 · 409 · 502 |
| POST | `/api/pagos/creditos` | DUENO | 200 · 502 |
| POST | `/api/pagos/webhook` | Stripe (firma `Stripe-Signature`) | 200 · 400 |
| GET | `/api/pagos/resultado?estado=` | Público | 200 |
| GET | `/api/admin/salones` | ADMIN | 200 · 403 |

## Variables de entorno de Render

Solo los nombres; los valores viven en el panel de Render.

| Variable | Para qué |
|---|---|
| `SPRING_DATASOURCE_URL` | URL JDBC de Supabase (Session Pooler, puerto 5432) |
| `SPRING_DATASOURCE_USERNAME` | Usuario de Supabase |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de Supabase |
| `JWT_SECRETO` | Secreto para firmar los JWT (32 caracteres o más) |
| `URL_PUBLICA` | URL pública del servicio en Render (para volver de Stripe) |
| `STRIPE_CLAVE_SECRETA` | Clave secreta de Stripe en modo prueba |
| `STRIPE_PRECIO_PRO` | Id del precio del plan PRO |
| `STRIPE_PRECIO_CREDITOS` | Id del precio del paquete de créditos |
| `STRIPE_SECRETO_WEBHOOK` | Secreto del destino de eventos de producción en Stripe |
| `GEMINI_LLAVE` | Llave de Gemini |

`PORT` la asigna Render. `STRIPE_URL_API` y `SILLON_IA_OPENAI_URL` no se configuran en Render: sus valores por defecto apuntan a Stripe y a Gemini reales; solo el calificador las cambia por sus simuladores.

## Documentos del proyecto

| Archivo | Qué tiene |
|---|---|
| [SPEC.md](SPEC.md) | Problema, roles, planes, reglas de negocio, contrato y lo que queda fuera de alcance |
| [AGENTS.md](AGENTS.md) | Reglas para el agente de IA en el IDE |
| [BITACORA-IA.md](BITACORA-IA.md) | Cada uso importante de IA: qué revisé y qué rechacé o corregí |
| [src/main/resources/prompts](src/main/resources/prompts) | Los dos prompts del producto: recordatorio y chatbot |

## Si Sillón tuviera 500 salones

Cuidaría primero el consumo de IA, porque cada respuesta cuesta tokens y un solo salón con mucho tráfico en el chatbot podría disparar la factura de todos: los créditos ya lo limitan, pero agregaría un límite de peticiones por minuto en las rutas públicas del chat.
Después cuidaría la agenda: la consulta de cruces y la de disponibilidad son las más usadas, así que revisaría sus índices y la concurrencia cuando dos clientes reservan la misma hora al mismo tiempo.
Y separaría los webhooks de Stripe en una cola, para que un pico de pagos no compita con las reservas por las conexiones a la base de datos.
