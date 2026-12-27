# 💈 Sillón

Agenda en línea para barberías y salones de belleza: los clientes reservan solo horas realmente libres y las citas no se cruzan.
Es un SaaS multi-inquilino en Java: todos los salones usan la misma API y cada uno ve solo sus datos.

## Producción

- API: `https://sillon-gomez080.onrender.com`
- Swagger: `https://sillon-gomez080.onrender.com/swagger-ui.html`

El plan gratuito de Render duerme el servicio cuando no se usa: la primera petición puede tardar cerca de un minuto.

## Stack

| Pieza | Tecnología |
|---|---|
| Lenguaje y framework | Java 17, Spring Boot 4.1, Maven |
| Base de datos | Spring Data JPA; MySQL en local y PostgreSQL (Supabase) en producción |
| Seguridad | Spring Security, JWT y BCrypt |
| Pagos | Stripe en modo prueba: suscripción, pago único y webhook firmado |
| IA | Gemini por HTTP con `RestClient`, y Claude como respaldo opcional |
| Documentación | springdoc (Swagger) |
| Pruebas | JUnit 5, Mockito y Postman |
| Despliegue | Docker y Render |

## Correrlo en local

Necesita JDK 17 y MySQL 8 encendido en `localhost:3306`. La base `sillon_db` se crea sola.

1. Copie `secrets.example.properties` como `secrets.properties` y escriba ahí sus valores. Git ignora ese archivo.
2. Arranque la aplicación:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   En Mac o Linux: `./mvnw spring-boot:run`.
3. Abra `http://localhost:8080/swagger-ui.html`.
4. Para recibir los avisos de pago, en otra terminal:

   ```bash
   stripe listen --forward-to localhost:8080/api/pagos/webhook
   ```

   Copie el secreto que imprime en `STRIPE_SECRETO_WEBHOOK` y reinicie la aplicación.

La aplicación arranca aunque falten las llaves de Stripe o de Gemini: solo fallan los pagos (502) y la IA (503).

## Verificarlo

**Tests de Java** (con MySQL encendido): `.\mvnw.cmd test`. Ninguno llama a Stripe ni a la IA.

**Colección de Postman**, en `postman/`:

1. Importe `sillon.postman_collection.json` y los dos entornos, `local` y `produccion`.
2. Elija un entorno y use **Run collection** con las carpetas 1 a 6. Cada ejecución crea sus propios datos, así que se puede repetir.
3. Para la carpeta 7, abra el enlace que la petición 47 deja en la consola de Postman y pague con la tarjeta de prueba `4242 4242 4242 4242`, una fecha futura y cualquier código. Después corra la carpeta 7.

La carpeta 5 necesita una llave de Gemini, y la 6, las llaves y los precios de Stripe en modo prueba.

## Endpoints

| Ruta | Quién | Para qué |
|---|---|---|
| `POST /api/auth/registro` | Público | Crear el salón y su dueño |
| `POST /api/auth/login` | Público | Iniciar sesión |
| `GET /api/publico/salones/{slug}` | Público | Ver el catálogo del salón |
| `GET /api/publico/salones/{slug}/disponibilidad` | Público | Ver las horas libres |
| `POST /api/publico/salones/{slug}/reservas` | Público | Reservar en línea |
| `POST /api/publico/salones/{slug}/chat` | Público | Conversar con el asistente |
| `GET /api/salon` | DUENO | Ver el salón, su plan y sus créditos |
| `PUT /api/salon/configuracion` | DUENO | Cambiar el horario |
| `POST /api/servicios` | DUENO | Crear un servicio |
| `GET /api/servicios` | DUENO, ESTILISTA | Listar los servicios |
| `PUT /api/servicios/{id}` | DUENO | Editar un servicio |
| `POST /api/estilistas` | DUENO | Crear un estilista |
| `GET /api/estilistas` | DUENO | Listar los estilistas |
| `GET /api/clientes` | DUENO | Listar los clientes |
| `POST /api/citas` | DUENO | Agendar una cita |
| `GET /api/citas?fecha=` | DUENO, ESTILISTA | Ver la agenda del día |
| `PATCH /api/citas/{id}/estado` | DUENO, ESTILISTA | Cambiar el estado de una cita |
| `POST /api/citas/{id}/recordatorio` | DUENO | Redactar un recordatorio con IA |
| `GET /api/solicitudes` | DUENO | Ver los casos que dejó el chatbot |
| `PATCH /api/solicitudes/{id}/atendida` | DUENO | Marcar un caso como atendido |
| `POST /api/pagos/suscripcion` | DUENO | Pagar el plan PRO |
| `POST /api/pagos/creditos` | DUENO | Comprar 200 créditos de IA |
| `POST /api/pagos/webhook` | Stripe | Recibir los avisos de pago |
| `GET /api/pagos/resultado?estado=` | Público | Página a la que vuelve Stripe |
| `GET /api/admin/salones` | ADMIN | Ver todos los salones |

El contrato completo está en [SPEC.md](SPEC.md), y las reglas del código, en [AGENTS.md](AGENTS.md).

## Variables de entorno en Render

| Variable | Para qué |
|---|---|
| `SPRING_DATASOURCE_URL` | URL JDBC del Session Pooler de Supabase |
| `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Usuario y contraseña de la base |
| `SPRING_DATASOURCE_HIKARI_MAXIMUMPOOLSIZE` | `5`: limita las conexiones a Supabase |
| `SPRING_DATASOURCE_HIKARI_INITIALIZATIONFAILTIMEOUT` | `120000`: reintenta la conexión al arrancar, porque el plan gratis es lento y el primer intento se cortó |
| `JWT_SECRETO` | Firma de las sesiones: texto aleatorio de 32 caracteres o más. Si falta, se usa un valor público e inseguro |
| `URL_PUBLICA` | URL de Render, sin `/` al final |
| `STRIPE_CLAVE_SECRETA` | Clave secreta de modo prueba |
| `STRIPE_PRECIO_PRO`, `STRIPE_PRECIO_CREDITOS` | Ids de los dos precios |
| `STRIPE_SECRETO_WEBHOOK` | Secreto del webhook de producción |
| `GEMINI_LLAVE` | Llave de Gemini |
| `CLAUDE_LLAVE` | Opcional: llave del proveedor de respaldo |

Render define `PORT`. No configure `STRIPE_URL_API` ni `SILLON_IA_OPENAI_URL`: por defecto apuntan a los servicios reales.

## Si Sillón tuviera 500 salones

Cuidaría primero la base de datos, porque ahí se almacena toda la información.

Si la base de datos falla, no funcionaría nada: ni las citas, ni el inicio de sesión, ni los pagos.

Hoy Sillón usa máximo 5 conexiones para todos los salones, así que con 500 habría que revisar ese límite.
