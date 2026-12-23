# 💈 Sillón · Backend SaaS Multi-tenant

Sillón es una API REST multi-inquilino para gestionar salones de belleza y barberías: centraliza catálogo, equipo, agenda sin cruces, reservas en línea, suscripciones con Stripe y atención automatizada con IA.  
Cada salón opera de forma aislada bajo su propio espacio, con zona horaria `America/Bogota`, control de créditos de IA y webhooks idempotentes.



---

## 🌐 Producción y Documentación (Swagger)

- **Producción (Render):** https://sillon-app.onrender.com
- **Swagger UI:** https://sillon-app.onrender.com/swagger-ui.html
- **OpenAPI JSON:** https://sillon-app.onrender.com/v3/api-docs

---

## 🛠️ Stack Tecnológico

- **Lenguaje y Framework:** Java 17, Spring Boot 4.1.3, Maven (`mvnw`)
- **Seguridad:** Spring Security + JWT (`jjwt` 0.13.0) sin estado (`STATELESS`)
- **Persistencia:** Spring Data JPA / Hibernate
- **Bases de datos:** MySQL (local) · PostgreSQL / Supabase (producción)
- **Pagos:** Stripe (`stripe-java` 33.4.2) + verificación de firma de webhooks
- **Inteligencia Artificial:** Gemini (vía endpoint compatible con OpenAI) con respaldo en Claude
- **Documentación API:** Springdoc OpenAPI / Swagger UI (`3.1.0`)
- **Pruebas:** JUnit 5 + Mockito
- **Contenedor y Despliegue:** Docker multietapa (`eclipse-temurin:17-jre`) en Render

---

## 🚀 Cómo correrlo en local

### 1. Base de datos (MySQL)
Crea una base de datos local en MySQL:

```sql
CREATE DATABASE sillon;
```

### 2. Configurar `secrets.properties`
Copia la plantilla `secrets.example.properties` en la raíz del proyecto como `secrets.properties` (ignorado por Git) y completa tus credenciales locales:

- **Windows (PowerShell):**
  ```powershell
  Copy-Item secrets.example.properties secrets.properties
  ```
- **Linux / macOS:**
  ```bash
  cp secrets.example.properties secrets.properties
  ```

Asegúrate de definir las propiedades que lee `src/main/resources/application.properties` (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` de al menos 32 caracteres, llaves de Stripe y `GEMINI_API_KEY`).

### 3. Escuchar webhooks con Stripe CLI
En una terminal aparte, inicia sesión y reenvía los eventos locales de Stripe al endpoint del backend:

```bash
stripe listen --forward-to localhost:8080/api/pagos/webhook
```

Copia el secreto `whsec_...` que imprime la CLI y colócalo en `STRIPE_WEBHOOK_SECRET` dentro de `secrets.properties`.

### 4. Arrancar la aplicación y ejecutar pruebas
- **Arrancar en local:**
  - Windows (PowerShell): `.\mvnw.cmd spring-boot:run`
  - Linux / macOS: `./mvnw spring-boot:run`
- **Ejecutar pruebas unitarias:**
  - Windows (PowerShell): `.\mvnw.cmd test`
  - Linux / macOS: `./mvnw test`

Una vez arriba, Swagger estará disponible en `http://localhost:8080/swagger-ui.html`.

---

## 🧪 Cómo verificarlo (Postman y Stripe)

- **Colección:** `postman/sillon-api.postman_collection.json`
- **Entornos:** `Sillón - Local` (`postman/sillon-local.postman_environment.json`) y `Sillón - Producción` (`postman/sillon-produccion.postman_environment.json`)
- **Carpetas a ejecutar (Collection Runner):** `01 - Autenticación` → `02 - Mi Salón` → `03 - Servicios` → `04 - Estilistas` → `05 - Público (Catálogo, Disponibilidad, Reserva y Chat)` → `06 - Agenda y Clientes` → `07 - Solicitudes de Contacto` → `08 - Pagos (Stripe)` *(y `09 - Administración` si tienes credenciales `ADMIN` configuradas en el entorno)*
- **Tarjeta de prueba (Stripe Sandbox):** `4242 4242 4242 4242` · cualquier fecha futura (ej. `12/30`) · cualquier CVC de 3 dígitos (ej. `123`).

---

## 📡 Tabla de Endpoints

| Método | Ruta | Acceso / Rol | Descripción |
|---|---|---|---|
| `POST` | `/api/auth/registro` | Público | Registra un salón y su dueño (plan `GRATIS`, 10 créditos IA) |
| `POST` | `/api/auth/login` | Público | Autentica usuario y devuelve token JWT |
| `GET` | `/api/publico/salones/{slug}` | Público | Consulta perfil, horario y catálogo activo del salón |
| `GET` | `/api/publico/salones/{slug}/disponibilidad` | Público | Calcula horarios disponibles en Java (`fecha`, `servicioId`, `estilistaId`) |
| `POST` | `/api/publico/salones/{slug}/reservas` | Público | Crea reserva en línea (`PENDIENTE`, origen `EN_LINEA`) |
| `POST` | `/api/publico/salones/{slug}/chat` | Público | Chatbot de catálogo con regla anti-promesas y escalamiento |
| `GET` | `/api/salon` | `DUENO` | Obtiene datos, plan y créditos del salón autenticado |
| `PUT` | `/api/salon/configuracion` | `DUENO` | Actualiza horario, apertura en domingos e intervalo |
| `POST` | `/api/servicios` | `DUENO` | Crea un servicio en el catálogo del salón |
| `GET` | `/api/servicios` | `DUENO`, `ESTILISTA` | Lista servicios del salón |
| `PUT` | `/api/servicios/{id}` | `DUENO` | Actualiza un servicio del salón |
| `POST` | `/api/estilistas` | `DUENO` | Crea un estilista (límite de 2 en plan `GRATIS`) |
| `GET` | `/api/estilistas` | `DUENO` | Lista estilistas del salón |
| `GET` | `/api/clientes` | `DUENO` | Lista clientes registrados del salón |
| `POST` | `/api/citas` | `DUENO` | Agenda una cita desde el salón (`CONFIRMADA`, origen `SALON`) |
| `GET` | `/api/citas` | `DUENO`, `ESTILISTA` | Lista citas del día (estilista solo ve las propias) |
| `PATCH` | `/api/citas/{id}/estado` | `DUENO`, `ESTILISTA` | Cambia el estado de una cita según máquina de estados |
| `GET` | `/api/solicitudes` | `DUENO` | Lista solicitudes de contacto escaladas por el chatbot |
| `PATCH` | `/api/solicitudes/{id}/atendida` | `DUENO` | Marca una solicitud de contacto como atendida |
| `POST` | `/api/pagos/suscripcion` | `DUENO` | Crea sesión de Checkout en Stripe para plan `PRO` |
| `POST` | `/api/pagos/creditos` | `DUENO` | Crea sesión de Checkout en Stripe para paquete de créditos |
| `POST` | `/api/pagos/webhook` | Público (firma Stripe) | Procesa eventos firmados de Stripe de forma idempotente |
| `GET` | `/api/pagos/resultado` | Público | Endpoint de retorno tras finalizar el checkout de Stripe |
| `GET` | `/api/admin/salones` | `ADMIN` | Lista todos los salones registrados en la plataforma |

---

## ⚙️ Variables de entorno en Render

Variables configuradas en el servicio de Render (solo nombres):

- `PORT`
- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `API_URL_PUBLICA`
- `JWT_SECRET`
- `STRIPE_API_KEY`
- `STRIPE_WEBHOOK_SECRET`
- `STRIPE_PRECIO_PRO_ID`
- `STRIPE_PRECIO_PAQUETE_ID`
- `GEMINI_API_KEY`
- `CLAUDE_API_KEY` *(opcional, respaldo de IA)*

---

## 💭 Si Sillón tuviera 500 salones, ¿qué parte del sistema cuidarías primero y por qué?

Cuidaría primero la **integridad del aislamiento multi-tenant y el rendimiento de las consultas de agenda en la base de datos**, indexando correctamente las citas por `(salon_id, estilista_id, inicio, fin)` y garantizando que ningún cálculo de disponibilidad o cruce haga escaneos completos con 500 salones operando en paralelo.  
En segundo lugar, protegería la **atomicidad en el consumo de créditos de IA y la idempotencia de los webhooks de Stripe**, ya que bajo alta concurrencia una condición de carrera podría permitir llamadas gratuitas a la IA (disparando costos externos) o aplicar dos veces una recarga de créditos.  
Finalmente, vigilaría los **límites de conexiones hacia Supabase (pooler) y los timeouts hacia proveedores de IA**, manteniendo las llamadas HTTP externas fuera de las transacciones de base de datos para no agotar el pool de conexiones ante picos de tráfico.
