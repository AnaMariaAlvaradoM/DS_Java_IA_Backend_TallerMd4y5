# Sillón · SPEC

Esta es la fuente de verdad del proyecto. Si algo del código o de un test contradice este archivo, se decide contra este archivo.

## 1. El problema

Las barberías y salones de belleza agendan por WhatsApp, en un cuaderno o de memoria. Eso causa citas cruzadas, clientes que olvidan su cita y preguntas de precios sin respuesta. Cada silla vacía es plata perdida que no se recupera.

Sillón es un SaaS multi-inquilino: una sola API y una sola base de datos atienden a muchos salones, y cada salón es un inquilino que nunca ve los datos de otro. El salón se registra, configura su horario, sus servicios y su equipo. Sus clientes reservan en línea viendo solo horarios realmente libres. El dueño genera recordatorios con IA para revisar y enviar a mano. Un asistente virtual responde precios y horarios y pasa a una persona lo que no puede resolver.

Es solo backend: API REST en Java 17 y Spring Boot 4.1, documentada con Swagger, probada con Postman y desplegada en Render con Supabase. Sin interfaz gráfica.

## 2. Roles

| Rol | Quién es | Qué puede hacer |
|---|---|---|
| Público | Cliente final, sin cuenta | Ver catálogo, ver disponibilidad, reservar y chatear |
| DUENO | Dueño del salón | Todo lo de su salón: configuración, servicios, estilistas, clientes, citas, recordatorios, pagos y solicitudes |
| ESTILISTA | Empleado del salón | Ver servicios, ver su propia agenda y marcar sus citas como COMPLETADA o NO_ASISTIO |
| ADMIN | Equipo de Sillón | Ver todos los salones de la plataforma |

### Permisos por ruta

| Acción | Público | DUENO | ESTILISTA | ADMIN |
|---|---|---|---|---|
| Registrarse e iniciar sesión | Sí | Sí | Sí | Sí |
| Ver catálogo, disponibilidad, reservar, chatear | Sí | Sí | Sí | Sí |
| Ver y configurar su salón | No | Sí | No | No |
| Crear y editar servicios | No | Sí | No | No |
| Ver servicios del salón | No | Sí | Sí | No |
| Crear y ver estilistas, ver clientes | No | Sí | No | No |
| Crear citas y pedir recordatorios con IA | No | Sí | No | No |
| Ver la agenda | No | Todas las del salón | Solo las suyas | No |
| Cambiar estado de una cita | No | Cualquier transición válida | Solo las suyas, a COMPLETADA o NO_ASISTIO | No |
| Pagar plan PRO o créditos, ver solicitudes | No | Sí | No | No |
| Ver todos los salones | No | No | No | Sí |

## 3. Planes y dinero

| Plan | Cómo se obtiene | Qué da |
|---|---|---|
| GRATIS | Al registrarse | Máximo 2 estilistas y 10 créditos de IA |
| PRO | Suscripción mensual en Stripe (15 USD) | Estilistas sin límite y +300 créditos al activarse |
| Paquete de créditos | Pago único en Stripe (5 USD) | +200 créditos |

Un crédito equivale a una respuesta de la IA. Se usan créditos porque cada respuesta le cuesta tokens a la plataforma y sin límite Sillón podría perder plata con sus mejores clientes.

Los números del negocio (10, 300, 200 y el límite de 2 estilistas) viven en `application.properties`, no en el código.

## 4. Reglas de negocio

Cada regla tiene al menos una prueba en la colección de Postman o en los tests.

### 4.1 Salones y cuentas

1. **Aislamiento.** Todo dato pertenece a un salón. Un usuario nunca ve ni modifica datos de otro salón. Si lo intenta, la respuesta es 404, como si el dato no existiera, para no revelar que existe. El `salonId` sale siempre del usuario autenticado, nunca de la URL ni del cuerpo.
2. **Registro.** Crea el salón y su dueño en una sola transacción: plan GRATIS, 10 créditos y horario por defecto (8:00 a. m. a 7:00 p. m., sin domingos, intervalo de 30 minutos).
3. **Correo único** en toda la plataforma, también para estilistas: 409. El correo se guarda en minúsculas y sin espacios.
4. **Slug.** Identificador de la URL pública, generado desde el nombre: sin tildes, en minúsculas, todo lo que no sea letra o número pasa a guion y se quitan guiones de los extremos. "Barbería La Navaja" queda `barberia-la-navaja`. Si ya existe se agrega `-2`, `-3`, etc.
5. **Horario.** La apertura debe ser anterior al cierre (409). El intervalo va de 15 a 60 minutos (400).
6. **Login.** Si falla, responde 401 con un mensaje genérico que no dice si falló el correo o la contraseña.

### 4.2 Catálogo y equipo

1. Un servicio dura entre 15 y 480 minutos y cuesta un número entero de pesos mayor que cero (400 si no).
2. Un estilista ofrece uno o más servicios de su mismo salón. Si envían un servicio de otro salón: 404.
3. **Límite del plan.** En plan GRATIS, crear el tercer estilista responde 402. En PRO no hay límite.
4. **Orden de validación al crear un estilista:** primero el límite del plan (402), luego el correo único (409) y al final que todos los servicios sean del salón (404). El límite del plan va primero porque no depende de los datos enviados y es la comprobación más barata: si el salón ya no puede tener más estilistas, no tiene sentido revisar nada más.
5. Los clientes no se crean a mano: nacen al agendar. El listado es de solo lectura.

### 4.3 Agenda

1. Una cita dura exactamente lo que dura su servicio. El sistema calcula la hora de fin.
2. La cita guarda el precio del servicio al momento de agendar. Si el precio cambia después, la cita conserva el suyo.
3. No se puede agendar en el pasado, fuera del horario, un domingo si el salón no abre, ni con un estilista que no ofrece el servicio: 409.
4. **Sin cruces.** Un estilista no puede tener dos citas que ocupen agenda y se crucen. Ocupan agenda las citas PENDIENTE y CONFIRMADA. Respuesta: 409.
5. **Regla de cruce.** Dos intervalos se cruzan si el inicio de uno es anterior al fin del otro y el fin del primero es posterior al inicio del segundo. Una cita que termina a las 10:45 no se cruza con otra que empieza a las 10:45.
6. La cita creada por el salón nace CONFIRMADA con origen SALON. La reservada en línea nace PENDIENTE con origen EN_LINEA.
7. Al agendar, el cliente se busca por teléfono dentro del salón y si no existe se crea. El teléfono se guarda solo con dígitos y el signo `+`.
8. **Disponibilidad.** La calcula Java, nunca la IA. Son las horas de inicio, cada intervalo desde la apertura, en las que el servicio cabe completo antes del cierre, sin cruzarse con otra cita ocupada del estilista y nunca en el pasado.
9. **Hora del salón.** "Hoy" y "ahora" se calculan con la zona horaria de Colombia (`America/Bogota`) usando un bean `Clock`, aunque el servidor esté en UTC.

#### Orden de validación al agendar

Un solo método privado, usado por la cita del salón y por la reserva en línea:

1. El servicio existe en el salón y está activo.
2. El estilista existe en el salón, está activo y ofrece ese servicio.
3. Se calcula el fin con la duración del servicio.
4. La cita no está en el pasado (con el reloj del proyecto).
5. Cumple el horario del salón: día de atención, empieza y termina el mismo día, no antes de abrir ni después de cerrar. El mensaje del 409 dice el horario del salón.
6. No se cruza con otra cita del estilista que ocupe agenda.
7. Se busca o crea el cliente, se copia el precio y se guarda con el estado y el origen que correspondan.

Supuesto (a confirmar con el calificador): servicio o estilista que no existen en el salón responden 404; servicio o estilista inactivos, o estilista que no ofrece el servicio, responden 409.

#### Máquina de estados de la cita

| Desde | Hacia | Caso real de negocio |
|---|---|---|
| PENDIENTE | CONFIRMADA | El salón acepta la reserva hecha en línea |
| PENDIENTE | CANCELADA | El salón o el cliente descartan la reserva antes de confirmarla |
| CONFIRMADA | COMPLETADA | El cliente fue atendido |
| CONFIRMADA | CANCELADA | El cliente avisó que no puede venir |
| CONFIRMADA | NO_ASISTIO | El cliente nunca llegó |

COMPLETADA, CANCELADA y NO_ASISTIO son finales. Cualquier otra transición responde 409. Ocupan agenda solo PENDIENTE y CONFIRMADA.

#### Cambio de estado: orden de comprobaciones

1. La cita existe en el salón (404).
2. Si es ESTILISTA: la cita debe ser suya (404, no se revela que existe).
3. Si es ESTILISTA: el destino debe ser COMPLETADA o NO_ASISTIO (403).
4. La transición debe ser válida (409).

Al devolver la cita después de cambiar el estado se guarda con `saveAndFlush` para que `fechaActualizacion` salga correcta.

### 4.4 Pagos

1. **El backend decide el precio.** El cliente de la API solo pide "plan PRO" o "paquete de créditos". Nunca envía un precio ni un id de precio.
2. Si el salón ya es PRO, pedir otra vez la suscripción responde 409 antes de llamar a Stripe.
3. El webhook verifica la firma de Stripe. Sin firma o con firma falsa: 400. El cuerpo se lee como texto plano.
4. **Idempotencia.** Cada evento se procesa una sola vez: se guarda su id y, si llega repetido, se ignora (responde `procesado: false`).
5. Pago del plan PRO confirmado: el salón pasa a PRO, guarda el id de la suscripción y suma 300 créditos. Paquete pagado: suma 200 créditos. Suscripción cancelada: el salón vuelve a GRATIS y conserva sus créditos.
6. Todo el procesamiento del webhook va en una sola transacción: si algo falla no queda ni el cambio ni el evento, y Stripe reintenta.
7. Eventos que se atienden: `checkout.session.completed` (solo si el estado de pago es `paid`) y `customer.subscription.deleted`.
8. Solo modo prueba. Tarjeta de prueba: 4242 4242 4242 4242.

### 4.5 Inteligencia artificial

1. **Un crédito por respuesta.** Antes de llamar a la IA se verifica que haya créditos; si no hay, 402 y la IA no se llama. El crédito se descuenta cuando la IA responde, con una sola actualización en la base que resta 1 solo si quedan créditos (así nunca quedan en negativo).
2. **Orden de toda funcionalidad con IA:**
   1. Validar lo que no depende de la IA (que exista la cita o el salón).
   2. Verificar créditos.
   3. Cargar el prompt y llamar a la IA.
   4. Consumir el crédito.
   5. Leer y validar el JSON.
   6. Aplicar las reglas de negocio y responder.
3. Ninguna llamada a la IA va dentro de una transacción de base de datos.
4. **Recordatorio.** Solo para citas PENDIENTE o CONFIRMADA (otra: 409). Java arma los datos verificados (servicio con duración, estilista, fecha en español de Colombia, hora, valor y dirección) y la IA solo redacta el mensaje. Una persona lo aprueba: Sillón no lo envía. El espacio invisible de "a. m." se reemplaza por un espacio normal. El mensaje debe existir, no estar vacío y tener máximo 700 caracteres (si no, 502).
5. **Chatbot.** Responde con el catálogo real del salón, tomado de la base de datos. No agenda, no cambia ni cancela citas: en esos casos escala. Al escalar crea una solicitud de contacto con los mensajes del cliente.
6. **Solicitud de contacto.** Los mensajes guardados son los textos del cliente (turnos `CLIENTE`) unidos, recortados a 2000 caracteres. Motivo PEDIDO_POR_IA si escaló la IA, REGLA_DE_SEGURIDAD si saltó la regla anti-promesas.
7. **Regla anti-promesas (en Java).** Si la respuesta del chatbot contiene, sin importar mayúsculas, "descuento", "cupón", "cupon", "gratis", "promoción", "promocion" o "reembols", el cliente recibe un mensaje seguro fijo y se crea la solicitud con motivo REGLA_DE_SEGURIDAD. Se acepta el falso positivo a propósito: es mejor que una persona atienda de más a que el bot prometa algo indebido. El crédito igual se consume, porque la IA ya respondió.
8. Toda respuesta de la IA se pide en JSON y se valida. Si no es JSON válido o le faltan datos: 502. Si ningún proveedor responde: 503.
9. El historial completo llega en cada petición (el modelo no recuerda). Se convierte en un solo mensaje con una línea por turno ("Cliente:" o "Asistente:"). El texto del cliente nunca va dentro de las instrucciones.
10. Las llaves viven en `secrets.properties` (local) o en variables de entorno (Render). Nunca en el código, nunca en Git, nunca en un prompt.

## 5. Contrato de la API

Las rutas, los métodos y los nombres de campos se respetan al pie de la letra: una prueba falla si un campo se llama distinto.

### Formatos generales

- Fechas: `AAAA-MM-DD`. Fecha y hora: `AAAA-MM-DDTHH:mm:ss`. Horas: `HH:mm` al enviar; Jackson las devuelve como `HH:mm:ss`.
- Precios: enteros en pesos colombianos, sin puntos ni decimales (`35000`).
- Enums como texto y sin tildes (`DUENO`, no `DUEÑO`).
- Rutas no públicas: cabecera `Authorization: Bearer <token>`.

### Formato único de error

Todos los errores, incluidos 401 y 403, responden con:

| Campo | Contenido |
|---|---|
| codigo | Número del código HTTP |
| error | Nombre estándar del código (por ejemplo `Conflict`) |
| mensaje | Explicación en español. En validación, los campos que fallaron con su mensaje, separados por punto y coma |
| fecha | Fecha y hora del error |

| Código | Cuándo se usa |
|---|---|
| 400 | Datos inválidos, JSON mal formado, parámetro faltante o de tipo inválido, firma de webhook inválida |
| 401 | Sin token, token inválido o credenciales incorrectas |
| 402 | Límite del plan GRATIS o salón sin créditos de IA |
| 403 | El rol no tiene permiso, o un estilista intenta una transición que no le corresponde |
| 404 | No existe, o pertenece a otro salón |
| 409 | Choca con una regla de negocio: cruce, horario, transición, correo repetido, plan ya activo |
| 502 | Stripe o la IA respondieron algo que no se pudo usar |
| 503 | Ningún proveedor de IA está disponible |

### Autenticación · `/api/auth` (público)

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/auth/registro` | salonNombre (máx. 100), ciudad (máx. 60), direccion (máx. 150), telefono (máx. 30), nombre (máx. 100), email (formato válido), password (8 a 72) | 201 con token, tipo ("Bearer"), expiraEnMinutos, usuarioId, nombre, rol, salonId, salonSlug · 400 · 409 |
| `POST /api/auth/login` | email, password | 200 con el mismo objeto del registro · 401 |

### Mi salón · `/api/salon` (DUENO)

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/salon` | — | 200 con id, nombre, slug, ciudad, direccion, telefono, plan, creditosIa, configuracion (horaApertura, horaCierre, abreDomingos, intervaloMinutos), fechaCreacion |
| `PUT /api/salon/configuracion` | horaApertura, horaCierre, abreDomingos, intervaloMinutos (15 a 60), todos obligatorios | 200 con el salón actualizado · 400 · 409 si abre después de cerrar |

### Servicios · `/api/servicios`

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/servicios` (DUENO) | nombre (máx. 80), descripcion (opcional, máx. 300), duracionMinutos (15 a 480), precio (mayor que 0), activo (opcional; si no llega, true) | 201 con id, nombre, descripcion, duracionMinutos, precio, activo · 400 |
| `GET /api/servicios` (DUENO y ESTILISTA) | — | 200 con la lista de servicios del salón |
| `PUT /api/servicios/{id}` (DUENO) | Lo mismo que el POST | 200 · 400 · 404 |

### Estilistas y clientes (DUENO)

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/estilistas` | nombre, email, password (8 a 72), servicioIds (al menos un id) | 201 con id, nombre, email, activo, servicios (lista de nombres) · 400 · 402 · 404 · 409 |
| `GET /api/estilistas` | — | 200 con la lista de estilistas del salón |
| `GET /api/clientes` | — | 200 con id, nombre y telefono de cada cliente del salón |

### Agenda · `/api/citas`

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/citas` (DUENO) | clienteNombre, clienteTelefono (7 a 30 caracteres), servicioId, estilistaId, inicio, nota (opcional, máx. 300) | 201 con la cita · 400 · 404 · 409 |
| `GET /api/citas?fecha=` (DUENO y ESTILISTA) | fecha opcional; si no llega, hoy | 200 con las citas del día ordenadas por hora. El estilista solo ve las suyas |
| `PATCH /api/citas/{id}/estado` (DUENO y ESTILISTA) | estado | 200 con la cita · 400 · 403 · 404 · 409 |
| `POST /api/citas/{id}/recordatorio` (DUENO) | — | 200 con citaId, telefonoCliente, mensaje, creditosRestantes, factura · 402 · 404 · 409 · 502 · 503 |

La cita se devuelve con: id, inicio, fin, estado, origen, precio, servicioId, servicioNombre, estilistaId, estilistaNombre, clienteNombre, clienteTelefono, nota, fechaCreacion, fechaActualizacion.

La factura de la IA tiene: proveedor, modelo, tokensEntrada, tokensSalida, costoEstimadoUsd, milisegundos.

El teléfono del cliente se valida a lo que llega (7 a 30 caracteres, 400 si no) y después se normaliza (solo dígitos y `+`) al buscar o crear el cliente.

### Público · `/api/publico/salones/{slug}` (sin token)

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/publico/salones/{slug}` | — | 200 con nombre, slug, ciudad, direccion, telefono, horario (texto), servicios (solo activos) y estilistas (id, nombre, servicioIds). Nunca correos · 404 |
| `GET …/disponibilidad?servicioId=&estilistaId=&fecha=` | Los tres parámetros son obligatorios | 200 con fecha, servicio, estilista, duracionMinutos, horariosLibres · 400 · 404 · 409 |
| `POST …/reservas` | Lo mismo que `POST /api/citas` | 201 con la cita PENDIENTE y origen EN_LINEA · 400 · 404 · 409 |
| `POST …/chat` | clienteNombre, clienteContacto (máx. 120), historial de 1 a 20 turnos, cada uno con rol (CLIENTE o ASISTENTE) y texto (máx. 500) | 200 con respuesta, escalado (true o false), solicitudId (o null), factura · 400 · 402 · 404 · 502 · 503 |

Texto del horario público: "Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m."

Decisión sobre la disponibilidad: `ReglasAgenda` devuelve lista vacía para un día cerrado o pasado. El 409 del endpoint se reserva para combinaciones inválidas (servicio o estilista inactivo, o estilista que no ofrece el servicio). Si el calificador espera otra cosa, se ajusta y se anota en la bitácora.

### Solicitudes del chatbot · `/api/solicitudes` (DUENO)

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/solicitudes` | — | 200 con id, clienteNombre, clienteContacto, mensajes, motivo, estado, fechaCreacion; las más recientes primero |
| `PATCH /api/solicitudes/{id}/atendida` | — | 200 · 404 · 409 si ya estaba atendida |

### Pagos · `/api/pagos`

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/pagos/suscripcion` (DUENO) | — | 200 con tipo (SUSCRIPCION_PRO), sesionId, urlPago · 409 si ya es PRO · 502 |
| `POST /api/pagos/creditos` (DUENO) | — | 200 con tipo (PAQUETE_CREDITOS), sesionId, urlPago · 502 |
| `POST /api/pagos/webhook` (Stripe) | El evento de Stripe y la cabecera `Stripe-Signature` | 200 con recibido y procesado · 400 si la firma no es válida |
| `GET /api/pagos/resultado?estado=` (público) | exito o cancelado | 200 con un mensaje |

La sesión de pago lleva el correo del dueño, las URL de éxito y cancelación (`/api/pagos/resultado` sobre la URL pública), el id del salón como referencia y una metadata con el id del salón y el tipo de compra. En la suscripción, la misma metadata va también en los datos de la suscripción.

### Administración · `/api/admin` (ADMIN)

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/admin/salones` | — | 200 con todos los salones · 403 para cualquier otro rol |

El primer ADMIN se crea registrando una cuenta normal y cambiando su rol a ADMIN directamente en la base de datos.

## 6. Modelo de datos

| Entidad (tabla) | Atributos | Relaciones |
|---|---|---|
| Salon (salones) | id, nombre, slug (único), ciudad, direccion, telefono, plan, creditosIa, stripeSuscripcionId, configuracion, fechaCreacion | Tiene usuarios, servicios, clientes, citas y solicitudes |
| ConfiguracionSalon (embebida en salones) | horaApertura, horaCierre, abreDomingos, intervaloMinutos | `@Embeddable` |
| Usuario (usuarios) | id, nombre, email (único), password (BCrypt), rol, activo | Muchos a uno con Salon; muchos a muchos con Servicio (tabla `estilista_servicios`) |
| Servicio (servicios) | id, nombre, descripcion, duracionMinutos, precio, activo | Muchos a uno con Salon |
| Cliente (clientes) | id, nombre, telefono | Muchos a uno con Salon; teléfono único dentro de cada salón |
| Cita (citas) | id, inicio, fin, precio, estado, origen, nota, fechaCreacion, fechaActualizacion | Muchos a uno con Salon, Cliente, Usuario (estilista) y Servicio |
| SolicitudContacto (solicitudes_contacto) | id, clienteNombre, clienteContacto, mensajes, motivo, estado, fechaCreacion | Muchos a uno con Salon |
| EventoStripe (eventos_stripe) | id (el id del evento de Stripe), tipo, fechaProcesado | Ninguna: evita procesar un evento dos veces |

### Enumeraciones (texto, sin tildes)

| Enum | Valores |
|---|---|
| Plan | GRATIS, PRO |
| Rol | DUENO, ESTILISTA, ADMIN |
| EstadoCita | PENDIENTE, CONFIRMADA, COMPLETADA, CANCELADA, NO_ASISTIO |
| OrigenCita | SALON, EN_LINEA |
| TipoCompra | SUSCRIPCION_PRO, PAQUETE_CREDITOS |
| MotivoSolicitud | PEDIDO_POR_IA, REGLA_DE_SEGURIDAD |
| EstadoSolicitud | PENDIENTE, ATENDIDA |

## 7. Seguridad

- Spring Security con JWT, BCrypt y roles. Sesión sin estado y CSRF deshabilitado.
- El token lleva el correo como sujeto, y el rol y el salón como datos adicionales.
- La autoridad es `ROLE_` más el rol. Las reglas usan `hasRole` sin el prefijo.
- Públicas: `/api/auth/**`, `/api/publico/**`, el webhook, `/api/pagos/resultado`, Swagger y `/error`.
- Los 401 y 403 usan el formato único de error.
- Los controladores reciben `@AuthenticationPrincipal` y pasan el `salonId` al servicio.

## 8. Configuración

- Todo en `application.properties`. Sin `.yml` ni perfiles.
- Secretos en `secrets.properties` (nunca se sube) con plantilla `secrets.example.properties`. La app debe arrancar aunque `secrets.properties` no exista.
- `STRIPE_URL_API` (por defecto `https://api.stripe.com`) y `sillon.ia.openai.url` (por defecto la de Gemini) son configurables, porque el calificador las cambia por simuladores.
- Zona horaria del negocio: `America/Bogota`.

## 9. Tests mínimos

Los tests de servicios no levantan Spring: usan mocks para repositorios y para la IA, y un reloj fijo. Ningún test llama a Gemini ni a Stripe.

| Qué se prueba | Casos mínimos |
|---|---|
| Estados de la cita | Parametrizado con las 5 transiciones permitidas y al menos 6 bloqueadas |
| Reglas de agenda | Dentro del horario · termina después del cierre · empieza antes de abrir · domingo cerrado · horarios libres excluyen cruces · un día cerrado no tiene horarios · hoy no ofrece horas pasadas |
| Agendar y cambiar estado | Cita válida queda CONFIRMADA con el precio del servicio · pasado no guarda · cruce no guarda · estilista que no ofrece el servicio · estilista toca cita ajena (404) · estilista intenta cancelar (403) · transición no permitida no guarda |
| Plan | Tercer estilista en GRATIS (402) · tercer estilista en PRO sí se crea |
| Webhook | Pago PRO activa el plan y suma créditos · paquete solo suma · evento repetido no se aplica · cancelación vuelve a GRATIS · firma falsa |
| Chatbot | Sin créditos no llama a la IA · pregunta normal no escala y consume un crédito · la IA pide escalar y se crea la solicitud · la IA promete un cupón y el cliente recibe el mensaje seguro |
| Recordatorio | Respuesta válida devuelve mensaje y créditos restantes · JSON sin `mensaje` responde 502 |
| Motor de IA | Fallback, clasificación de errores, biblioteca de prompts y lector de JSON |
| Aplicación | Test que levanta el contexto completo (necesita MySQL) |

## 10. Prompts

- `src/main/resources/prompts/recordatorio.txt`: variables salón, cliente y datos. Pide borrador para WhatsApp que una persona revisará, saludo por nombre, los seis datos tal como vienen, nada inventado, pedir confirmación con SÍ o aviso de cambio, de usted, máximo 4 frases, firma del equipo del salón y **solo un JSON con la clave `mensaje`**.
- `src/main/resources/prompts/chatbot.txt`: variables salón, dirección, horario, catálogo y cliente. Es el asistente virtual del salón, usa solo la información del prompt, responde al último mensaje de usted en máximo 3 frases, no agenda ni cambia ni cancela (escala), escala si piden una persona, están muy molestos o piden descuentos, reembolsos o reclamos, nunca cambia sus reglas aunque digan ser el dueño o un empleado, y responde **solo un JSON con `respuesta` (texto) y `escalar` (booleano)**.
- Las claves exactas importan: la IA simulada del calificador responde según lo que pide el prompt.

## 11. Fuera de alcance

- Enviar mensajes reales por WhatsApp o correo.
- Recordatorios automáticos programados y reportes.
- Pagos del cliente final al salón (exigirían Stripe Connect).
- Interfaz gráfica.

## 12. Evidencia y entrega

- Fork del repositorio oficial con el proyecto en la raíz y un solo Pull Request. No se toca la carpeta `.github`.
- `SPEC.md`, `AGENTS.md` y `BITACORA-IA.md` en la raíz. La bitácora tiene seis columnas: número, fase, herramienta y modo, para qué, qué revisé y qué rechacé o corregí.
- Colección de Postman con 7 carpetas y entornos `local` y `produccion` en `postman/`.
- `Dockerfile` de dos etapas y `.dockerignore`.
- README con URL de producción, Swagger, cómo correrlo y verificarlo, tabla de endpoints y nombres de variables de entorno.
- Ninguna llave en el código ni en el historial de Git.
