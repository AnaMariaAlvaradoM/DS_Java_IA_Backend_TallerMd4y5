# SPEC.md · Especificación de Sillón

## 1. El problema y la solución
En Colombia, miles de barberías y salones de belleza agendan citas por WhatsApp o en cuadernos físicos, lo que genera citas cruzadas, sillas vacías por olvido de los clientes y pérdida de reservas fuera del horario laboral.

**Sillón** es un SaaS multi-inquilino (API REST en Java con Spring Boot) donde cada barbería o salón administra su propio espacio aislado:
- Configura su horario, catálogo de servicios y equipo de estilistas.
- Permite a sus clientes consultar disponibilidad real y reservar en línea sin crear cuenta.
- Evita citas cruzadas o fuera de horario mediante reglas estrictas en Java.
- Permite escalar planes y comprar créditos de IA mediante Stripe.
- Ofrece generación de borradores de recordatorios por WhatsApp y un chatbot con catálogo real y escalamiento humano.

## 2. Roles y permisos
| Acción | Público | DUENO | ESTILISTA | ADMIN |
|---|---|---|---|---|
| Registrarse, iniciar sesión | Sí | Sí | Sí | Sí |
| Ver catálogo público, disponibilidad, reservar, chatear | Sí | Sí | Sí | Sí |
| Ver y configurar su salón | No | Sí | No | No |
| Crear y editar servicios | No | Sí | No | No |
| Ver servicios del salón | No | Sí | Sí | No |
| Crear y ver estilistas, ver clientes | No | Sí | No | No |
| Crear citas, pedir recordatorios con IA | No | Sí | No | No |
| Ver la agenda | No | Todas las del salón | Solo las suyas | No |
| Cambiar el estado de una cita | No | Cualquier transición válida | Solo las suyas, a `COMPLETADA` o `NO_ASISTIO` | No |
| Pagar plan PRO o créditos, ver/atender solicitudes | No | Sí | No | No |
| Ver todos los salones | No | No | No | Sí |

## 3. Planes y monetización (Stripe)
- **Plan GRATIS:** Asignado al registrarse. Máximo 2 estilistas y 10 créditos de IA de cortesía.
- **Plan PRO:** Suscripción mensual en Stripe. Estilistas ilimitados y +300 créditos de IA al activarse. Si la suscripción se cancela en Stripe, el salón vuelve a GRATIS conservando sus créditos.
- **Paquete de créditos de IA:** Pago único en Stripe que suma +200 créditos de IA.
- **1 crédito = 1 respuesta exitosa de la IA.**

## 4. Reglas de negocio

### Salones y cuentas
1. **Aislamiento multi-inquilino:** Todo dato pertenece a un salón. Un usuario nunca ve ni modifica datos de otro salón; si intenta acceder a un recurso ajeno, la API responde `404`.
2. **Registro:** Crea el salón y su dueño en una sola transacción, en plan `GRATIS`, con `10` créditos de IA y horario por defecto (`08:00` a `19:00`, `abreDomingos = false`, `intervaloMinutos = 30`).
3. **Correo único:** Un correo no puede repetirse en toda la plataforma (ni dueños ni estilistas): `409`. Se normaliza en minúsculas y sin espacios.
4. **Slug:** Identificador público único generado desde el nombre del salón en minúsculas, sin tildes ni espacios, separado por guiones. Si ya existe, se añade `-2`, `-3`, etc.
5. **Horario:** `horaApertura` debe ser anterior a `horaCierre` (`409`). `intervaloMinutos` debe estar entre 15 y 60 (`400`).

### Catálogo y equipo
1. **Servicios:** Duración entre 15 y 480 minutos y precio entero en pesos colombianos mayor que 0 (`400` si no cumple).
2. **Estilistas:** Ofrecen uno o más servicios pertenecientes a su mismo salón. Si se envía un servicio inexistente o de otro salón: `404`.
3. **Límite del plan:** En plan `GRATIS`, intentar crear un tercer estilista responde `402`. En `PRO` no hay límite.

### Agenda y citas
1. **Duración y precio congelado:** La hora de fin se calcula sumando la duración del servicio. La cita guarda el precio del servicio en el momento de agendar (cambios posteriores en el catálogo no alteran citas ya creadas).
2. **Validación de horario y pasado:** No se puede agendar en el pasado, fuera del horario del salón, en domingo si el salón no abre domingos, ni con un estilista que no ofrezca el servicio (`409`).
3. **Sin cruces:** Un estilista no puede tener dos citas que ocupen agenda (`PENDIENTE` o `CONFIRMADA`) y se solapen (`inicio1 < fin2 && fin1 > inicio2`). Respuesta: `409`.
4. **Origen y estado inicial:** Cita creada por el salón nace `CONFIRMADA` (`SALON`). Reserva en línea nace `PENDIENTE` (`EN_LINEA`).
5. **Clientes:** Al agendar, se busca por teléfono normalizado (solo dígitos y `+`) dentro del salón; si no existe, se crea automáticamente.
6. **Transiciones de estado:**
   - `PENDIENTE` → `CONFIRMADA` o `CANCELADA`
   - `CONFIRMADA` → `COMPLETADA`, `CANCELADA` o `NO_ASISTIO`
   - `COMPLETADA`, `CANCELADA` y `NO_ASISTIO` son estados finales (`409` ante cualquier transición).
7. **Permisos del estilista:** Solo cambia sus propias citas (`404` si es de otro estilista) y únicamente a `COMPLETADA` o `NO_ASISTIO` (`403` si intenta otro estado como `CANCELADA`).
8. **Disponibilidad:** Calculada en Java (nunca por IA) usando la zona horaria `America/Bogota` mediante `Clock`. Lista los inicios de cada intervalo donde el servicio cabe completo antes del cierre, sin cruces y sin horas pasadas.

### Pagos (Stripe)
1. **Precio controlado por backend:** El cliente solo solicita suscripción PRO o paquete de créditos; el backend selecciona el `priceId`.
2. **Suscripción duplicada:** Si el salón ya es `PRO`, solicitar suscripción responde `409`.
3. **Webhook seguro e idempotente:** Verifica `Stripe-Signature` (`400` si falta o es inválida). Registra el `id` de cada `EventoStripe` para no procesar un evento dos veces.
4. **Efectos:** `checkout.session.completed` (estado `"paid"`) activa `PRO` + 300 créditos o suma 200 créditos según metadata. `customer.subscription.deleted` devuelve el salón a `GRATIS` conservando créditos.

### Inteligencia artificial
1. **Créditos:** Antes de llamar a la IA se verifica que haya créditos (`402` si es 0). El crédito se descuenta atómicamente tras la respuesta de la IA.
2. **Recordatorio:** Solo para citas `PENDIENTE` o `CONFIRMADA` (`409` en otro caso). Java arma los datos verificados; la IA redacta un borrador para WhatsApp (máximo 700 caracteres) en JSON con clave `mensaje`.
3. **Chatbot:** Usa el catálogo real y horario del salón desde la base de datos. No agenda, cambia ni cancela citas (escala creando `SolicitudContacto` con motivo `PEDIDO_POR_IA`).
4. **Regla anti-promesas:** Si la respuesta del chatbot contiene `"descuento"`, `"cupón"`, `"cupon"`, `"gratis"`, `"promoción"`, `"promocion"` o `"reembols"` (sin distinguir mayúsculas), se reemplaza por un mensaje seguro fijo y se crea solicitud con motivo `REGLA_DE_SEGURIDAD`.
5. **Validación JSON y fallback:** Toda respuesta de IA se exige en JSON válido con las claves esperadas (`502` si es inválido). Si todos los proveedores fallan: `503`.

## 5. Contrato de la API
- **Formato único de error** (todos los errores, incluidos `401` y `403`): `{ "codigo", "error", "mensaje", "fecha" }`.
- **Fechas:** `AAAA-MM-DD`, fecha-hora `AAAA-MM-DDTHH:mm:ss`, horas `HH:mm` entrada / `HH:mm:ss` salida. Precios enteros en COP.
- **Rutas:**
  - `POST /api/auth/registro`, `POST /api/auth/login`
  - `GET /api/salon`, `PUT /api/salon/configuracion`
  - `POST /api/servicios`, `GET /api/servicios`, `PUT /api/servicios/{id}`
  - `POST /api/estilistas`, `GET /api/estilistas`, `GET /api/clientes`
  - `POST /api/citas`, `GET /api/citas?fecha=`, `PATCH /api/citas/{id}/estado`, `POST /api/citas/{id}/recordatorio`
  - `GET /api/publico/salones/{slug}`, `GET /api/publico/salones/{slug}/disponibilidad`, `POST /api/publico/salones/{slug}/reservas`, `POST /api/publico/salones/{slug}/chat`
  - `GET /api/solicitudes`, `PATCH /api/solicitudes/{id}/atendida`
  - `POST /api/pagos/suscripcion`, `POST /api/pagos/creditos`, `POST /api/pagos/webhook`, `GET /api/pagos/resultado?estado=`
  - `GET /api/admin/salones`

## 6. Fuera de alcance
- Envío real de mensajes por WhatsApp o correo electrónico.
- Recordatorios automáticos programados y reportes analíticos.
- Pagos del cliente final hacia el salón (Stripe Connect).
- Interfaz gráfica web o móvil.
