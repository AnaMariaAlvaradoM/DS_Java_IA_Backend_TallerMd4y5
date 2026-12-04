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

---

# SPEC · Sillón · Fase 3: catálogo y equipo

## Problema
El dueño necesita definir su catálogo de servicios, registrar a sus estilistas con los servicios que dominan y consultar los clientes de su salón, aplicando los límites de su plan.

## Objetivo de la fase 3
Implementar CRUD de servicios, creación y listado de estilistas con relación muchos a muchos y límite del plan `GRATIS`, y entidad/listado de clientes.

## Fuera de alcance (llega después)
Citas, agenda, disponibilidad, portal público, pagos e IA.

## Reglas de negocio
1. Un servicio dura entre `15` y `480` minutos y cuesta un entero mayor que `0` (`400` si no). Si `activo` no llega, es `true`.
2. Toda consulta de servicio por `id` filtra por `id` y `salonId` a la vez (de otro salón → `404`).
3. `Usuario` incorpora relación `@ManyToMany` con `Servicio` (`estilista_servicios`) y un método para verificar si ofrece un servicio.
4. Orden de validaciones al crear estilista:
   1. Límite del plan: en `GRATIS`, crear el 3.º estilista responde `402` (en `PRO` no hay límite).
   2. Correo único en toda la plataforma (`409`).
   3. Todos los `servicioIds` (mínimo 1) existen y pertenecen al mismo salón (`404`).
5. `Cliente` tiene restricción única por `(salon_id, telefono)`. El método "buscar o crear" normaliza el teléfono dejando solo dígitos y `+`. El listado es solo lectura.

### Orden de validación al crear un estilista (`POST /api/estilistas`)

1. **Límite del plan (`402`):** Si el salón está en plan `GRATIS` y ya cuenta con 2 estilistas, se rechaza la creación. En plan `PRO` no hay límite.
2. **Correo único (`409`):** Se verifica que el correo (normalizado en minúsculas y sin espacios) no exista en toda la plataforma.
3. **Servicios del salón (`404`):** Se verifica que todos los `servicioIds` enviados existan y pertenezcan al mismo salón del usuario autenticado.

**Justificación del orden:**
El límite del plan se valida primero porque es una restricción comercial previa: no tiene sentido consultar la unicidad del correo ni verificar servicios en la base de datos si el salón no tiene permiso para agregar más personal, y evita frustrar al dueño pidiéndole corregir datos cuando igualmente requiere actualizar a `PRO`.


## Endpoints

| Método | Ruta | Rol | Request | Respuesta |
|---|---|---|---|---|
| POST | `/api/servicios` | `DUENO` | `nombre` (máx. 80), `descripcion` (opc., máx. 300), `duracionMinutos` (15-480), `precio` (>0), `activo` (opc.) | `201`: `id`, `nombre`, `descripcion`, `duracionMinutos`, `precio`, `activo` · `400` |
| GET | `/api/servicios` | `DUENO`, `ESTILISTA` | — | `200`: lista de servicios del salón |
| PUT | `/api/servicios/{id}` | `DUENO` | Igual que POST | `200` · `400` · `404` |
| POST | `/api/estilistas` | `DUENO` | `nombre`, `email`, `password` (8 a 72), `servicioIds` (mín. 1) | `201`: `id`, `nombre`, `email`, `activo`, `servicios` (nombres) · `400` · `402` · `404` · `409` |
| GET | `/api/estilistas` | `DUENO` | — | `200`: lista de estilistas del salón |
| GET | `/api/clientes` | `DUENO` | — | `200`: lista con `id`, `nombre`, `telefono` del salón |

## Criterios de aceptación
- [ ] Servicio de 5 minutos o precio negativo devuelve `400`; editar servicio de otro salón devuelve `404`.
- [ ] Crear 1.º y 2.º estilista en `GRATIS` devuelve `201`; el 3.º devuelve `402`.
- [ ] Asignar un `servicioId` de otro salón a un estilista devuelve `404`.

---

# SPEC · Sillón · Fase 4: la agenda

## Problema
Agendar manualmente provoca citas cruzadas, reservas fuera de horario y falta de trazabilidad sobre el estado real de cada atención.

## Objetivo de la fase 4
Implementar la entidad `Cita`, la máquina de estados, `ReglasAgenda` sin dependencias de BD y los endpoints internos de agenda con permisos por rol.

## Fuera de alcance (llega después)
Catálogo/reservas públicas por slug, recordatorios con IA y chatbot.

## Reglas de negocio
1. `EstadoCita` (`PENDIENTE`, `CONFIRMADA`, `COMPLETADA`, `CANCELADA`, `NO_ASISTIO`) encapsula `puedeCambiarA(destino)` y `ocupaAgenda()` (`PENDIENTE` y `CONFIRMADA`).
   - Transiciones válidas: `PENDIENTE → CONFIRMADA | CANCELADA`; `CONFIRMADA → COMPLETADA | CANCELADA | NO_ASISTIO`. Las demás son finales (`409`).
2. `OrigenCita`: `SALON` (nace `CONFIRMADA`) y `EN_LINEA` (nace `PENDIENTE`).
3. `ReglasAgenda` (sin BD):
   - Valida día habilitado (domingo solo si `abreDomingos`), mismo día y dentro de `[horaApertura, horaCierre]` (`409`).
   - Calcula horarios libres cada `intervaloMinutos` donde el servicio cabe antes del cierre, sin cruces y nunca en el pasado.
   - Regla de cruce: `inicioA < finB && finA > inicioB` (citas contiguas no se cruzan).
4. Método único de agendar en orden estricto: (1) servicio del salón y activo, (2) estilista del salón, activo y ofrece el servicio, (3) calcula `fin = inicio + duracionMinutos`, (4) no está en el pasado (`Clock`), (5) cumple horario, (6) sin cruces en estados que ocupan agenda, (7) busca/crea cliente, congela precio del servicio y guarda.
5. Permisos en agenda: el estilista solo ve sus citas en `GET /api/citas`; en `PATCH` solo modifica las suyas (cita de otro estilista → `404`) y solo hacia `COMPLETADA` o `NO_ASISTIO` (otro estado → `403`). Guardar cambio de estado con `saveAndFlush` para reflejar `fechaActualizacion`.

## Endpoints

| Método | Ruta | Rol | Request / Query | Respuesta |
|---|---|---|---|---|
| POST | `/api/citas` | `DUENO` | `clienteNombre`, `clienteTelefono` (7 a 30), `servicioId`, `estilistaId`, `inicio`, `nota` (opc., máx. 300) | `201`: cita (`CONFIRMADA`, `SALON`) · `400` · `404` · `409` |
| GET | `/api/citas` | `DUENO`, `ESTILISTA` | `?fecha=` (opc., defecto hoy Colombia) | `200`: citas del día ordenadas por hora |
| PATCH | `/api/citas/{id}/estado` | `DUENO`, `ESTILISTA` | `estado` | `200`: cita actualizada · `400` · `403` · `404` · `409` |

*Objeto Cita:* `id`, `inicio`, `fin`, `estado`, `origen`, `precio`, `servicioId`, `servicioNombre`, `estilistaId`, `estilistaNombre`, `clienteNombre`, `clienteTelefono`, `nota`, `fechaCreacion`, `fechaActualizacion`.

## Criterios de aceptación
- [ ] Cita en pasado, domingo cerrado, después del cierre o con estilista que no ofrece el servicio devuelve `409`.
- [ ] Confirmar una cita devuelve `fechaActualizacion` posterior a `fechaCreacion`; pasar `CONFIRMADA → PENDIENTE` devuelve `409`.
- [ ] Un estilista recibe `404` al tocar cita de otro estilista, `403` al intentar cancelar la suya y `200` al marcarla `COMPLETADA`.

---

# SPEC · Sillón · Fase 5: la cara pública del salón

## Problema
Los clientes finales necesitan ver servicios, consultar horarios realmente libres y reservar en línea sin crear cuenta ni acceder a información privada del salón.

## Objetivo de la fase 5
Exponer los endpoints públicos por `slug` para catálogo, disponibilidad calculada en Java y reservas en línea.

## Fuera de alcance (llega después)
Chatbot público, pagos con Stripe e integración con IA.

## Reglas de negocio
1. El catálogo público busca el salón por `slug` (`404` si no existe) y expone solo servicios activos y estilistas activos con sus `servicioIds`, además del horario en texto legible. Nunca expone correos ni contraseñas.
2. La disponibilidad requiere los tres parámetros (`servicioId`, `estilistaId`, `fecha` → `400` si falta alguno) y delega el cálculo a `ReglasAgenda` usando las citas que ocupan agenda ese día.
3. La reserva en línea reutiliza el mismo método de agendar de la Fase 4, creando la cita en estado `PENDIENTE` y origen `EN_LINEA`.

## Endpoints

| Método | Ruta | Rol | Request / Query | Respuesta |
|---|---|---|---|---|
| GET | `/api/publico/salones/{slug}` | Público | — | `200`: `nombre`, `slug`, `ciudad`, `direccion`, `telefono`, `horario`, `servicios` (activos), `estilistas` (`id`, `nombre`, `servicioIds`) · `404` |
| GET | `/api/publico/salones/{slug}/disponibilidad` | Público | `?servicioId=&estilistaId=&fecha=` | `200`: `fecha`, `servicio`, `estilista`, `duracionMinutos`, `horariosLibres` · `400` · `404` · `409` |
| POST | `/api/publico/salones/{slug}/reservas` | Público | Igual que `POST /api/citas` | `201`: cita (`PENDIENTE`, `EN_LINEA`) · `400` · `404` · `409` |

## Criterios de aceptación
- [ ] El JSON de `GET /api/publico/salones/{slug}` no contiene ningún `"@"`.
- [ ] Tras reservar un corte de 45 min a las `10:00`, la disponibilidad excluye `9:30`, `10:00` y `10:30`, e incluye `11:00`.
- [ ] Intentar agendar desde el salón a las `10:30` con el mismo estilista devuelve `409`.

---

# SPEC · Sillón · Fase 6: pagos con Stripe

## Problema
Los salones en plan `GRATIS` necesitan un mecanismo seguro para pasar a `PRO` o comprar paquetes de créditos sin que el cliente manipule precios ni duplique abonos.

## Objetivo de la fase 6
Integrar Stripe Checkout (suscripción `PRO` y pago único de créditos) y un webhook con firma verificada e idempotencia transaccional.

## Fuera de alcance (llega después)
Cobros reales (solo modo prueba) y pagos del cliente final al salón (Stripe Connect).

## Reglas de negocio
1. El backend decide el precio y el `price_id` según `TipoCompra` (`SUSCRIPCION_PRO`, `PAQUETE_CREDITOS`); el cliente nunca envía precios.
2. `StripeClient` se construye con la clave secreta y la URL base leída de `STRIPE_URL_API`.
3. Si el salón ya está en `PRO`, solicitar suscripción responde `409` antes de llamar a Stripe.
4. La sesión incluye correo del dueño, URLs de resultado sobre `URL_PUBLICA`, `salonId` como referencia y metadata (`salonId`, `tipoCompra`, también en `subscription_data` para `PRO`).
5. Webhook verifica `Stripe-Signature` sobre el cuerpo en texto plano (`400` si falta o es inválida) y valida idempotencia con `EventoStripe` (`eventos_stripe`): si el `id` ya existe, responde `200` con `procesado: false`.
6. En una sola transacción: `checkout.session.completed` (`paid`) aplica `PRO` (`stripeSuscripcionId` + `300` créditos) o paquete (`+200` créditos); `customer.subscription.deleted` regresa a `GRATIS` conservando créditos; se guarda `EventoStripe`.

## Endpoints

| Método | Ruta | Rol | Request / Query | Respuesta |
|---|---|---|---|---|
| POST | `/api/pagos/suscripcion` | `DUENO` | — | `200`: `tipo` (`SUSCRIPCION_PRO`), `sesionId`, `urlPago` · `409` · `502` |
| POST | `/api/pagos/creditos` | `DUENO` | — | `200`: `tipo` (`PAQUETE_CREDITOS`), `sesionId`, `urlPago` · `502` |
| POST | `/api/pagos/webhook` | Stripe | Payload texto plano + `Stripe-Signature` | `200`: `recibido`, `procesado` · `400` |
| GET | `/api/pagos/resultado` | Público | `?estado=exito` o `cancelado` | `200`: mensaje informativo |

## Criterios de aceptación
- [ ] Pagar `PRO` con tarjeta de prueba actualiza el salón a `PRO`, suma `300` créditos y permite crear el 3.º estilista.
- [ ] Reenviar un evento ya procesado devuelve `procesado: false` sin duplicar créditos.
- [ ] Webhook sin firma responde `400`; un `ESTILISTA` intentando pagar recibe `403`.

---

# SPEC · Sillón · Fase 7: el motor de IA

## Problema
Las llamadas a modelos de IA pueden fallar, tardar o consumir presupuesto sin control si no cuentan con fallback, medición de costos y descuento atómico de créditos.

## Objetivo de la fase 7
Integrar el motor de IA con `RestClient`, respaldo entre proveedores, carga de prompts desde archivos, validación JSON y servicio de créditos por respuesta.

## Fuera de alcance (llega después)
Endpoints de recordatorio y chatbot (Fases 8 y 9).

## Reglas de negocio
1. Sin SDKs de IA ni Spring AI: llamadas HTTP con `RestClient`, prefijo de configuración `sillon.ia` y URL OpenAI/Gemini leída de `sillon.ia.openai.url`.
2. Fallback entre proveedor principal (formato OpenAI/Gemini) y respaldo (formato Claude). Errores `400`/`401`/`403`/`404` se loguean como `ERROR`; temporales (`429`, `5xx`, timeout) como `WARN`. Si todos fallan → `503`.
3. Nunca registrar en logs llaves de API ni mensajes de clientes.
4. Créditos: verificar saldo (`0` → `402` sin llamar IA) y consumir con actualización atómica en BD para evitar saldos negativos por concurrencia.
5. Orden obligatorio en toda función con IA (fuera de `@Transactional`): (1) validar dominio, (2) verificar créditos, (3) cargar prompt y llamar IA, (4) consumir 1 crédito, (5) leer y validar JSON (`502` si falla), (6) aplicar reglas y responder.

## Componentes clave
- `ia/`: interfaz `ProveedorIA`, proveedor formato OpenAI (Gemini), proveedor formato Claude, asistente con fallback, propiedades `sillon.ia.*`, fábrica HTTP con timeout, `BibliotecaPrompts`, `LectorJsonIA` y `FacturaIA` (`proveedor`, `modelo`, `tokensEntrada`, `tokensSalida`, `costoEstimadoUsd`, `milisegundos`).
- Servicio de créditos (`verificar` y `consumir` atómico en BD).

## Criterios de aceptación
- [ ] Ninguna llamada HTTP a proveedores de IA se ejecuta dentro de una transacción de base de datos.
- [ ] Con llave de Gemini inválida y respaldo no disponible, el log muestra `ERROR` y el flujo devuelve `503`.

---

# SPEC · Sillón · Fase 8: recordatorio con IA

## Problema
Redactar recordatorios manuales para cada cita quita tiempo al dueño, pero dejar que la IA invente fechas o precios generaría errores graves con el cliente.

## Objetivo de la fase 8
Generar borradores de recordatorio para WhatsApp donde Java calcula y verifica todos los datos y la IA solo redacta el mensaje.

## Fuera de alcance (llega después)
Envío real por WhatsApp y recordatorios programados automáticamente.

## Reglas de negocio
1. Solo aplica a citas del salón en estado `PENDIENTE` o `CONFIRMADA` (otro estado → `409`, sin gastar créditos; cita de otro salón → `404`).
2. Java arma las 6 líneas verificadas: Servicio (con duración), Estilista, Fecha (español Colombia), Hora (`10:30 a. m.` reemplazando el espacio invisible por espacio normal), Valor (`$35.000`) y Dirección.
3. El prompt vive en `src/main/resources/prompts/recordatorio.txt` con variables `salon`, `cliente` y `datos`, exigiendo responder solo un JSON con la clave exacta **`mensaje`** (borrador revisado por persona, de usted, máx. 4 frases, sin inventar datos ni descuentos).
4. Se valida que `mensaje` exista, no esté vacío y tenga máximo `700` caracteres (`502` si incumple).

## Endpoints

| Método | Ruta | Rol | Request | Respuesta |
|---|---|---|---|---|
| POST | `/api/citas/{id}/recordatorio` | `DUENO` | — | `200`: `citaId`, `telefonoCliente`, `mensaje`, `creditosRestantes`, `factura` · `402` · `404` · `409` · `502` · `503` |

## Criterios de aceptación
- [ ] El recordatorio de una cita válida incluye estilista y hora, devuelve `factura` y descuenta 1 crédito.
- [ ] Pedir recordatorio de una cita `COMPLETADA` devuelve `409` y no descuenta créditos.

---

# SPEC · Sillón · Fase 9: chatbot del salón

## Problema
Los clientes preguntan precios y horarios a cualquier hora, pero un bot sin datos reales ni controles en código puede inventar información o prometer descuentos indebidos.

## Objetivo de la fase 9
Implementar el chatbot público alimentado por el catálogo real del salón, con escalamiento a solicitudes de contacto y regla anti-promesas ejecutada en Java.

## Fuera de alcance (llega después)
Memoria persistente de conversaciones y agendamiento automático desde el chat.

## Reglas de negocio
1. El conocimiento (horario y servicios activos con duración y precio) se construye desde la BD del salón en cada petición.
2. El prompt vive en `src/main/resources/prompts/chatbot.txt` con variables `salon`, `direccion`, `horario`, `catalogo` y `cliente`, exigiendo solo JSON con las claves exactas **`respuesta`** (texto) y **`escalar`** (booleano).
3. El historial completo (`1` a `20` turnos, `rol` `CLIENTE`/`ASISTENTE`, `texto` máx. `500`) se envía como mensaje de usuario, nunca mezclado con las instrucciones.
4. Si la IA pide escalar (`escalar: true`), se crea `SolicitudContacto` (`solicitudes_contacto`) con los mensajes del cliente (máx. `2000` chars), estado `PENDIENTE` y motivo `PEDIDO_POR_IA`.
5. **Regla anti-promesas en Java:** si `respuesta` contiene `"descuento"`, `"cupón"`, `"cupon"`, `"gratis"`, `"promoción"`, `"promocion"` o `"reembols"` (sin distinguir mayúsculas), se reemplaza por un mensaje seguro fijo y se crea solicitud con motivo `REGLA_DE_SEGURIDAD`.
6. Marcar una solicitud como atendida cambia su estado a `ATENDIDA` (`404` si es de otro salón; `409` si ya estaba atendida).

## Endpoints

| Método | Ruta | Rol | Request | Respuesta |
|---|---|---|---|---|
| POST | `/api/publico/salones/{slug}/chat` | Público | `clienteNombre`, `clienteContacto` (máx. 120), `historial` (1-20 turnos) | `200`: `respuesta`, `escalado`, `solicitudId`, `factura` · `400` · `402` · `404` · `502` · `503` |
| GET | `/api/solicitudes` | `DUENO` | — | `200`: `id`, `clienteNombre`, `clienteContacto`, `mensajes`, `motivo`, `estado`, `fechaCreacion` (más recientes primero) |
| PATCH | `/api/solicitudes/{id}/atendida` | `DUENO` | — | `200` · `404` · `409` |

## Criterios de aceptación
- [ ] Pregunta sobre precio de servicio responde sin escalar (`escalado: false`, `solicitudId: null`).
- [ ] Petición de reserva escala y devuelve `solicitudId`.
- [ ] Intento de inyección pidiendo el cupón `SILLA50` devuelve el mensaje seguro sin mencionar cupón/descuento y crea solicitud con motivo `REGLA_DE_SEGURIDAD`.

---

# SPEC · Sillón · Fase 10: tests automáticos

## Problema
Sin pruebas automatizadas, cualquier ajuste futuro puede romper silenciosamente reglas críticas de agenda, pagos o seguridad.

## Objetivo de la fase 10
Construir la suite de tests JUnit 5 + Mockito que verifique las reglas de negocio con reloj fijo y sin llamadas externas reales.

## Fuera de alcance (llega después)
Colección de pruebas HTTP en Postman (Fase 13).

## Reglas de negocio
1. Los tests unitarios de servicios no levantan Spring: usan mocks de repositorios/IA y `Clock` fijo. Ningún test llama a Gemini ni a Stripe reales.
2. Nunca se modifica una aserción de un test para hacerlo pasar; un fallo es una revisión contra esta SPEC.

## Componentes clave
- Tests parametrizados de `EstadoCita` (5 transiciones válidas, >= 6 bloqueadas).
- Tests de `ReglasAgenda` (horario válido, antes de abrir, después de cerrar, domingo cerrado, exclusión de cruces, día cerrado y horas pasadas hoy).
- Tests de citas (creación `CONFIRMADA` con precio congelado, pasado, cruce, estilista sin servicio, cita ajena `404`, cancelar como estilista `403`, transición inválida).
- Tests de límite del plan (`402` en `GRATIS` vs. `201` en `PRO`).
- Tests de webhook Stripe (`PRO`, paquete créditos, idempotencia, cancelación a `GRATIS`, firma falsa `400`).
- Tests de chatbot, recordatorio (`502` sin `mensaje`, `402` sin créditos, regla anti-promesas) y motor de IA (fallback, clasificación de errores, prompts, JSON) + test de contexto completo.

## Criterios de aceptación
- [ ] `mvn test` termina en `BUILD SUCCESS` con todos los tests en verde (objetivo >= 30 tests cubriendo todos los casos mínimos).

---

# SPEC · Sillón · Fase 11: Swagger

## Problema
Una API REST sin documentación interactiva dificulta probar los endpoints y entender qué rutas requieren autenticación.

## Objetivo de la fase 11
Exponer la documentación OpenAPI/Swagger con todas las rutas ordenadas y autenticación Bearer JWT funcional.

## Fuera de alcance (llega después)
Despliegue en la nube (Fase 12).

## Reglas de negocio
1. Swagger UI accesible públicamente en `/swagger-ui.html` con título `"Sillón API"`.
2. Esquema de seguridad Bearer JWT configurado y aplicado a todos los controladores protegidos.
3. Controladores agrupados con etiquetas numeradas en orden exacto: `0 Público`, `1 Autenticación`, `2 Mi salón`, `3 Servicios`, `4 Estilistas`, `5 Clientes`, `6 Agenda`, `7 Pagos`, `8 Solicitudes`, `9 Administración`.

## Componentes clave
- Configuración OpenAPI en `compartido/`.
- Anotaciones `@Tag` y `@SecurityRequirement` en los controladores.

## Criterios de aceptación
- [ ] Swagger muestra las 22 rutas agrupadas en el orden oficial.
- [ ] Al autenticar con token de dueño en `Authorize`, `GET /api/salon` responde `200` desde Swagger UI.

---

# SPEC · Sillón · Fase 12: despliegue en Render con Supabase

## Problema
Una API que solo corre en local no demuestra portabilidad, conexión a base de datos en la nube ni recepción de webhooks reales en producción.

## Objetivo de la fase 12
Contenerizar Sillón con Docker y desplegarlo en Render conectado a Supabase (PostgreSQL) y al webhook de producción de Stripe.

## Fuera de alcance (llega después)
Colección de Postman y documentación final del repositorio (Fase 13).

## Reglas de negocio
1. `Dockerfile` multietapa: compilación con Maven + Java 17 (sin tests) y ejecución con JRE 17. `.dockerignore` excluye `target`, `.git` y `secrets.properties`.
2. Supabase se conecta mediante el **Session Pooler** (puerto `5432`, evita IPv6).
3. Variables de entorno obligatorias en Render: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRETO` (>= 32 caracteres, distinto al local), `URL_PUBLICA`, `STRIPE_CLAVE_SECRETA`, `STRIPE_PRECIO_PRO`, `STRIPE_PRECIO_CREDITOS`, `STRIPE_SECRETO_WEBHOOK` y `GEMINI_LLAVE`.
4. **No configurar** `STRIPE_URL_API` ni `SILLON_IA_OPENAI_URL` en Render (usan sus valores por defecto hacia Stripe y Gemini reales).
5. Webhook de producción en Stripe Dashboard apuntando a `<URL_PUBLICA>/api/pagos/webhook` para `checkout.session.completed` y `customer.subscription.deleted`.

## Componentes clave
- `Dockerfile` y `.dockerignore` en la raíz del repositorio.
- Base de datos en Supabase, Web Service en Render y destino de webhook en Stripe Dashboard.

## Criterios de aceptación
- [ ] `https://<tu-servicio>.onrender.com/swagger-ui.html` abre correctamente.
- [ ] Registro, login y un pago de prueba con tarjeta `4242` dejan el salón en `PRO` en Supabase.