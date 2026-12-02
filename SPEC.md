# SPEC · Sillón · Especificación técnica y de negocio

## Reglas transversales (aplican a todas las fases)
- **Negocio:** Sillón es un backend SaaS multi-inquilino para barberías y salones de belleza (`com.devsenior.sillon`). Cada salón es un inquilino aislado.
- **Aislamiento multi-inquilino:** todo dato pertenece a un salón. Intentar leer o modificar datos de otro salón responde siempre **404** (nunca 403, para no revelar existencia).
- **Fechas y horas:**
  - Fechas: `AAAA-MM-DD`.
  - Fecha y hora: `AAAA-MM-DDTHH:mm:ss` (ej. `2026-10-20T10:30:00`).
  - Horas: `HH:mm` al recibir; Jackson responde `HH:mm:ss`.
  - "Hoy" y "ahora" se calculan siempre con la zona horaria `America/Bogota` mediante un bean `Clock`.
- **Precios:** números enteros en pesos colombianos (COP), sin puntos ni decimales (ej. `35000`).
- **Formato único de error:** todos los errores (incluidos `401` y `403`) devuelven:

| Campo | Contenido |
|---|---|
| `codigo` | Número HTTP (ej. `409`) |
| `error` | Nombre estándar del código (ej. `Conflict`) |
| `mensaje` | Explicación en español. En validaciones: campos y mensajes separados por `;` |
| `fecha` | Fecha y hora del error (`AAAA-MM-DDTHH:mm:ss`) |

- **Mapa oficial de códigos HTTP:** `400` (validación, JSON inválido, parámetro faltante, firma webhook inválida), `401` (sin token, token inválido o credenciales incorrectas), `402` (límite plan `GRATIS` o sin créditos de IA), `403` (rol sin permiso o transición prohibida al estilista), `404` (no existe o es de otro salón), `409` (regla de negocio), `502` (respuesta inutilizable de Stripe o IA), `503` (ningún proveedor de IA disponible).
- **Fuera de alcance global:** envío real por WhatsApp o correo, recordatorios programados (`@Scheduled`), reportes, pagos del cliente final al salón (Stripe Connect) e interfaz gráfica.

---

# SPEC · Sillón · Fase 0: preparar el terreno

## Problema
Sin una estructura base limpia, configuración externalizada y secretos fuera de Git, el proyecto no compila de forma reproducible ni puede ser probado por el calificador automático.

## Objetivo de la fase 0
Inicializar el proyecto Spring Boot en la raíz del fork, configurar `application.properties` sin secretos versionados y crear `SPEC.md`, `AGENTS.md` y `BITACORA-IA.md`.

## Fuera de alcance (llega después)
Entidades JPA, manejo global de errores, seguridad JWT y endpoints de negocio.

## Reglas de negocio
1. El proyecto Maven (`pom.xml`) vive en la raíz del fork junto a `README.md`; la carpeta `.github/` no se modifica.
2. Stack fijo: Java 17, Spring Boot `4.1.x` (sin sufijo `.RELEASE`), Maven, sin Lombok, sin Spring AI ni SDKs de IA.
3. Jackson 3: `ObjectMapper` desde `tools.jackson.databind`; anotaciones desde `com.fasterxml.jackson.annotation`.
4. Configuración solo en `application.properties` (nunca `.yml` ni perfiles): puerto desde `PORT` (defecto `8080`), MySQL local `sillon_db`, `ddl-auto=update`, `open-in-view=false`, zona `America/Bogota`, créditos (`10` registro, `300` PRO, `200` paquete) y límite de estilistas GRATIS (`2`).
5. Secretos en `secrets.properties` (ignorado en `.gitignore` y `.cursorignore`) o variables de entorno con valores de relleno para que la app siempre arranque.
6. URLs externas configurables para el calificador: `STRIPE_URL_API` (defecto `https://api.stripe.com`) y `sillon.ia.openai.url` (`SILLON_IA_OPENAI_URL`).

## Componentes clave
- `pom.xml` con Spring Web, JPA, MySQL, PostgreSQL, Validation, Security, HTTP Client (`spring-boot-starter-restclient`), `springdoc-openapi-starter-webmvc-ui` (3.x), `stripe-java` y `jjwt` (`api`, `impl`, `jackson`).
- `src/main/resources/application.properties`.
- `secrets.example.properties`, `secrets.properties` (local, no versionado), `.gitignore` y `.cursorignore`.
- `SPEC.md`, `AGENTS.md` y `BITACORA-IA.md`.

## Criterios de aceptación
- [ ] `git status` no muestra `secrets.properties`.
- [ ] La aplicación arranca correctamente incluso si `secrets.properties` no existe.
- [ ] Primer commit subido y Pull Request abierto hacia el repositorio oficial con nombre completo.

---

# SPEC · Sillón · Fase 1: la base SaaS (salones, usuarios y errores)

## Problema
Múltiples salones compartirán la misma base de datos y necesitan un modelo de inquilino claro, zona horaria consistente y respuestas de error uniformes desde el inicio.

## Objetivo de la fase 1
Construir el manejo global de errores, el reloj en hora de Colombia, la generación de slugs únicos y las entidades base `Salon` y `Usuario`.

## Fuera de alcance (llega después)
Spring Security, JWT, endpoints de registro/login y relación muchos a muchos con servicios.

## Reglas de negocio
1. Todo error usa el formato único de cuatro campos (`codigo`, `error`, `mensaje`, `fecha`) gestionado por un `@RestControllerAdvice` en `compartido/`.
2. El bean `Clock` usa `America/Bogota` y se inyecta por constructor en cualquier componente que calcule "hoy" o "ahora".
3. El `slug` se genera desde `nombre`: sin tildes, minúsculas, caracteres no alfanuméricos reemplazados por guiones, sin guiones en los extremos. Si ya existe, agrega `-2`, `-3`, etc.
4. `ConfiguracionSalon` es `@Embeddable` con valores por defecto: `08:00` a `19:00`, `abreDomingos: false`, `intervaloMinutos: 30`.
5. Todos los enums se persisten con `@Enumerated(EnumType.STRING)` y sin tildes (`DUENO`, no `DUEÑO`).

## Componentes clave
- `compartido/`: DTO de error, excepciones propias (`400`, `401`, `402`, `403`, `404`, `409`, `502`, `503`), `@RestControllerAdvice` y bean `Clock`.
- `salon/`: enum `Plan` (`GRATIS`, `PRO`), `ConfiguracionSalon` (`@Embeddable`), entidad `Salon` (`salones`), `SalonRepository` (búsqueda/existencia por `slug`, búsqueda por `stripeSuscripcionId`) y generador de slug.
- `usuario/`: enum `Rol` (`DUENO`, `ESTILISTA`, `ADMIN`) y entidad `Usuario` (`usuarios`) con `@ManyToOne` a `Salon`.

## Criterios de aceptación
- [ ] Hibernate crea correctamente las tablas `salones` y `usuarios`.
- [ ] `"Barbería La Navaja"` genera `barberia-la-navaja` y una colisión genera `barberia-la-navaja-2`.
- [ ] El manejo global cubre validaciones, JSON mal formado y parámetros faltantes o con tipo inválido.

---

# SPEC · Sillón · Fase 2: seguridad con JWT y roles

## Problema
Sin autenticación stateless ni control de acceso por rol y salón, cualquier usuario podría consultar o alterar información de otros salones o acceder a rutas administrativas.

## Objetivo de la fase 2
Implementar autenticación JWT, registro transaccional de salón y dueño, inicio de sesión, reglas de acceso por rol, gestión de `Mi salón` y vista de administración.

## Fuera de alcance (llega después)
Servicios, estilistas, clientes, citas, rutas públicas de reserva, Stripe e IA.

## Reglas de negocio
1. `UsuarioPrincipal` (`UserDetails`) expone `id`, `salonId`, `email`, `password`, `rol`, `activo` y autoridad `ROLE_<ROL>`. Los controladores toman `salonId` desde `@AuthenticationPrincipal`, nunca desde la URL o el body.
2. Registro crea salón (`GRATIS`, `10` créditos, configuración por defecto, slug único) y dueño (`DUENO`, contraseña `BCrypt`, email en minúsculas y sin espacios) en una sola transacción. Correo duplicado → `409`.
3. Login devuelve `401` con mensaje genérico (no revela si falló correo o contraseña).
4. Sesión stateless y CSRF deshabilitado. Rutas públicas: `/api/auth/**`, `/api/publico/**`, `/api/pagos/webhook`, `/api/pagos/resultado`, Swagger y `/error`.
5. Errores `401` y `403` de Spring Security devuelven el formato único de error.
6. En `PUT /api/salon/configuracion`: `intervaloMinutos` entre `15` y `60` (`400`), y `horaApertura` anterior a `horaCierre` (`409`).

## Endpoints

| Método | Ruta | Rol | Request | Respuesta |
|---|---|---|---|---|
| POST | `/api/auth/registro` | Público | `salonNombre` (máx. 100), `ciudad` (máx. 60), `direccion` (máx. 150), `telefono` (máx. 30), `nombre` (máx. 100), `email`, `password` (8 a 72) | `201`: `token`, `tipo` (`"Bearer"`), `expiraEnMinutos`, `usuarioId`, `nombre`, `rol`, `salonId`, `salonSlug` · `400` · `409` |
| POST | `/api/auth/login` | Público | `email`, `password` | `200`: mismo objeto del registro · `401` |
| GET | `/api/salon` | `DUENO` | — | `200`: `id`, `nombre`, `slug`, `ciudad`, `direccion`, `telefono`, `plan`, `creditosIa`, `configuracion`, `fechaCreacion` |
| PUT | `/api/salon/configuracion` | `DUENO` | `horaApertura`, `horaCierre`, `abreDomingos`, `intervaloMinutos` (todos obligatorios) | `200`: salón actualizado · `400` · `409` |
| GET | `/api/admin/salones` | `ADMIN` | — | `200`: lista de todos los salones · `403` |

## Criterios de aceptación
- [ ] Registro devuelve `201` con token y rol `DUENO`; correo repetido devuelve `409`; datos inválidos devuelven `400` nombrando campos.
- [ ] `GET /api/salon` sin token devuelve `401` con el formato único de error.
- [ ] Configurar `horaApertura` posterior a `horaCierre` devuelve `409`.
- [ ] Un `DUENO` en `GET /api/admin/salones` recibe `403` con el formato único de error.