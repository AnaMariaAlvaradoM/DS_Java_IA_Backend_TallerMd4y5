# 💈 Sillón · Backend SaaS de Agenda Inteligente

API REST multi-inquilino en **Java 17** y **Spring Boot 4.1** para barberías y salones de belleza: gestión de agenda sin cruces, catálogo público, reservas en línea, pagos y suscripciones con Stripe, recordatorios con IA y chatbot con escalamiento y regla anti-promesas.

## Despliegue en producción (Render + Supabase)

- **URL de producción (Render):** `https://TU-APP.onrender.com` *(reemplaza `TU-APP` por el subdominio real de tu servicio en Render antes de hacer el último `git push`)*
- **Swagger UI:** `https://TU-APP.onrender.com/swagger-ui.html` (local: `http://localhost:8080/swagger-ui.html`)
- **Especificación OpenAPI JSON:** `https://TU-APP.onrender.com/v3/api-docs` (local: `http://localhost:8080/v3/api-docs`)

### Guía rápida para desplegar en Render con Supabase

1. **Base de datos en Supabase (PostgreSQL):**
   - Crea un proyecto en Supabase y copia la cadena de conexión **Session Pooler** (IPv4 compatible con Render).
   - Formato para `SPRING_DATASOURCE_URL`:
     ```text
     jdbc:postgresql://<host>.pooler.supabase.com:5432/postgres?sslmode=require
     ```
2. **Servicio Web en Render:**
   - Conecta tu fork de GitHub en Render como **Web Service** con runtime **Docker** (usa el `Dockerfile` de la raíz).
   - Configura las variables de entorno en Render (ver tabla más abajo), incluyendo `URL_PUBLICA=https://<tu-app>.onrender.com`.
3. **Webhook en Stripe (modo prueba):**
   - En Stripe Dashboard → Developers → Webhooks, agrega el endpoint `https://<tu-app>.onrender.com/api/pagos/webhook`.
   - Eventos a suscribir: `checkout.session.completed` y `customer.subscription.deleted`.
   - Copia el *Signing secret* (`whsec_...`) en `STRIPE_SECRETO_WEBHOOK` de Render.

---

## Cómo correrlo y verificarlo en local

### Requisitos
- Java 17 (o superior compatible con `<java.version>17</java.version>`)
- MySQL 8 en `localhost:3306`
- Maven Wrapper incluido (`mvnw` / `mvnw.cmd`)

### Configuración local
1. Copia la plantilla [secrets.example.properties](secrets.example.properties) como `secrets.properties` (ignorado por Git) y completa tus claves de prueba.
2. Arranca la aplicación:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. Ejecuta toda la suite de pruebas (JUnit 5 + Mockito + arranque de contexto Spring):
   ```powershell
   .\mvnw.cmd clean test
   ```
4. Prueba con Docker:
   ```powershell
   docker build -t sillon-api .
   docker run -p 8080:8080 --env-file secrets.properties sillon-api
   ```
5. Prueba con Postman importando la colección y los dos entornos de `postman/`.

---

## Variables de entorno

| Variable | Uso | Valor por defecto local |
|---|---|---|
| `PORT` | Puerto HTTP del servidor | `8080` |
| `SPRING_DATASOURCE_URL` | JDBC de MySQL (local) o PostgreSQL/Supabase (producción) | `jdbc:mysql://localhost:3306/sillon_db?createDatabaseIfNotExist=true` |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base de datos | `root` |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base de datos | `admin` |
| `JWT_SECRETO` | Secreto HMAC para firmar tokens JWT (mínimo 32 caracteres) | relleno de arranque |
| `URL_PUBLICA` | URL base pública para redirecciones de Stripe Checkout | `http://localhost:8080` |
| `STRIPE_URL_API` | URL base de la API de Stripe (o simulador) | `https://api.stripe.com` |
| `STRIPE_CLAVE_SECRETA` | Clave secreta de Stripe (`sk_test_...`) | `sin-configurar` |
| `STRIPE_SECRETO_WEBHOOK` | Secreto de firma del webhook (`whsec_...`) | `sin-configurar` |
| `STRIPE_PRECIO_PRO` | ID de precio mensual para el plan PRO | `price_pro_relleno` |
| `STRIPE_PRECIO_CREDITOS` | ID de precio único para paquete de +200 créditos | `price_creditos_relleno` |
| `GEMINI_LLAVE` | API key de Gemini (formato compatible con OpenAI) | `sin-configurar` |
| `SILLON_IA_OPENAI_URL` | Endpoint base del proveedor principal OpenAI-compatible | `https://generativelanguage.googleapis.com/v1beta/openai` |
| `SILLON_IA_CLAUDE_URL` | Endpoint base del proveedor de respaldo (Ollama/Anthropic) | `http://localhost:11434` |

---

## Endpoints principales

| Módulo | Método y ruta | Acceso | Descripción |
|---|---|---|---|
| Auth | `POST /api/auth/registro` | Público | Registra salón + dueño (GRATIS, 10 créditos) |
| Auth | `POST /api/auth/login` | Público | Inicia sesión y devuelve JWT |
| Salón | `GET /api/salon` | `DUENO` | Consulta datos, plan, créditos y horario |
| Salón | `PUT /api/salon/configuracion` | `DUENO` | Actualiza horario, domingos e intervalo |
| Servicios | `POST /api/servicios` | `DUENO` | Crea un servicio |
| Servicios | `GET /api/servicios` | `DUENO`, `ESTILISTA` | Lista servicios del salón |
| Servicios | `PUT /api/servicios/{id}` | `DUENO` | Edita un servicio |
| Equipo | `POST /api/estilistas` | `DUENO` | Crea estilista (máx. 2 en GRATIS) |
| Equipo | `GET /api/estilistas` | `DUENO` | Lista estilistas del salón |
| Clientes | `GET /api/clientes` | `DUENO` | Lista clientes del salón |
| Agenda | `POST /api/citas` | `DUENO` | Agenda cita `CONFIRMADA` desde el salón |
| Agenda | `GET /api/citas?fecha=` | `DUENO`, `ESTILISTA` | Agenda diaria filtrada por rol |
| Agenda | `PATCH /api/citas/{id}/estado` | `DUENO`, `ESTILISTA` | Cambia estado respetando transiciones |
| IA | `POST /api/citas/{id}/recordatorio` | `DUENO` | Genera borrador de recordatorio y descuenta 1 crédito |
| Público | `GET /api/publico/salones/{slug}` | Público | Catálogo público sin correos |
| Público | `GET /api/publico/salones/{slug}/disponibilidad` | Público | Horarios libres reales calculados en Java |
| Público | `POST /api/publico/salones/{slug}/reservas` | Público | Crea reserva `PENDIENTE` en línea |
| Público / IA | `POST /api/publico/salones/{slug}/chat` | Público | Chatbot con catálogo real y anti-promesas |
| Solicitudes | `GET /api/solicitudes` | `DUENO` | Lista solicitudes escaladas |
| Solicitudes | `PATCH /api/solicitudes/{id}/atendida` | `DUENO` | Marca solicitud como atendida |
| Pagos | `POST /api/pagos/suscripcion` | `DUENO` | Crea sesión Checkout para plan PRO |
| Pagos | `POST /api/pagos/creditos` | `DUENO` | Crea sesión Checkout para +200 créditos |
| Pagos | `POST /api/pagos/webhook` | Stripe | Procesa eventos firmados con idempotencia |
| Pagos | `GET /api/pagos/resultado` | Público | Página de retorno tras pago o cancelación |
| Admin | `GET /api/admin/salones` | `ADMIN` | Lista todos los salones de la plataforma |
| Docs | `GET /v3/api-docs` / `GET /swagger-ui.html` | Público | Especificación OpenAPI y Swagger UI |
