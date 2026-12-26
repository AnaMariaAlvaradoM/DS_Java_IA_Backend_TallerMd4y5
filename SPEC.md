# SPEC.md · Sillón

Agenda inteligente para barberías y salones de belleza. Este documento define qué hace el producto; `AGENTS.md` define cómo se escribe el código.

## 1. El problema

Una barbería que agenda por WhatsApp o en papel pierde clientes, porque el dueño no alcanza a contestar y ellos buscan cita en otra parte. También se cruzan las citas, porque el dueño no se acuerda o no revisa lo que anotó. Con Sillón, cada persona ve si hay turno a la hora que necesita y elige su cita, sin depender de la memoria del dueño.

Sillón es un SaaS multi-inquilino: todos los salones usan la misma API y cada uno ve solo sus datos.

## 2. Roles y permisos

| Acción | Público | DUENO | ESTILISTA | ADMIN |
|---|---|---|---|---|
| Registrarse e iniciar sesión | Sí | Sí | Sí | Sí |
| Ver catálogo y disponibilidad, reservar y chatear | Sí | Sí | Sí | Sí |
| Ver y configurar su salón | No | Sí | No | No |
| Crear y editar servicios | No | Sí | No | No |
| Ver servicios del salón | No | Sí | Sí | No |
| Crear y ver estilistas, ver clientes | No | Sí | No | No |
| Crear citas y pedir recordatorios con IA | No | Sí | No | No |
| Ver la agenda | No | Todas las del salón | Solo las suyas | No |
| Cambiar el estado de una cita | No | Cualquier transición válida | Solo las suyas, a COMPLETADA o NO_ASISTIO | No |
| Pagar el plan o créditos, ver solicitudes | No | Sí | No | No |
| Ver todos los salones | No | No | No | Sí |

El primer ADMIN se registra como una cuenta normal y su rol se cambia directamente en la base de datos.

## 3. Planes y créditos

| Producto | Pago | Qué recibe el salón |
|---|---|---|
| Plan GRATIS | Ninguno | Máximo 2 estilistas y 10 créditos de IA al registrarse |
| Plan PRO | Suscripción mensual | Estilistas sin límite y 300 créditos más al activarse |
| Paquete de créditos | Pago único | 200 créditos más |

Un crédito equivale a una respuesta de la IA.

## 4. Reglas de negocio

### 4.1 Salones y cuentas

1. **Aislamiento.** Cada salón ve solo sus propios datos. Si alguien pide un dato de otro salón, Sillón responde 404, "no existe", para no revelar datos: un 403 confirmaría que ese dato existe y es de otro salón.
2. **Registro.** Al registrarse, el dueño recibe su cuenta y su salón al mismo tiempo. El salón empieza en plan GRATIS, con 10 créditos de IA y horario de 8:00 a. m. a 7:00 p. m., sin domingos y con intervalos de 30 minutos.
3. **Correo único.** Un correo se usa una sola vez en toda la plataforma, también entre estilistas (409). Al iniciar sesión solo se piden correo y contraseña: si el mismo correo estuviera en dos salones, Sillón no sabría cuál abrir.
4. **Slug.** Es la parte de la dirección que identifica a cada salón. Sale de su nombre, en minúsculas, sin tildes y con guiones en lugar de espacios: `barberia-la-navaja`. Si ya existe, se le agrega un número (`barberia-la-navaja-2`), porque con la misma dirección un cliente podría reservar en el salón equivocado.
5. **Horario.** La apertura va antes del cierre (409): si estuvieran al revés, los clientes no verían ninguna hora libre. El intervalo de la agenda está entre 15 y 60 minutos (400).

### 4.2 Catálogo y equipo

1. **Datos del servicio.** Un servicio dura entre 15 y 480 minutos y su precio es un número entero de pesos mayor que cero (400). Si durara 0 minutos, la cita terminaría a la misma hora en que empieza, no ocuparía tiempo en la agenda y se podrían reservar varias a la vez.
2. **Servicios del estilista.** Un estilista ofrece uno o más servicios, siempre de su mismo salón. Si alguno es de otro salón, Sillón responde 404 y no crea la cuenta: ese servicio no le pertenece y no debe revelar que existe.
3. Para crear un estilista, Sillón revisa en este orden:
   1. **Límite del plan (402).** Va primero porque, si el cupo está lleno, no sirve de nada corregir los demás datos.
   2. **Correo único (409).** Va segundo porque es una sola búsqueda y, si ya está en uso, no hace falta revisar los servicios.
   3. **Servicios del mismo salón (404).** Van al final porque hay que comprobar cada uno.

### 4.3 Agenda

1. **Duración.** La cita dura lo mismo que su servicio, y Sillón calcula la hora de fin.
2. **Precio.** La cita guarda el precio que tenía el servicio al momento de agendar. Si después cambia, la cita conserva el suyo, porque ese fue el valor que el cliente aceptó. El precio nuevo solo aplica a las citas nuevas.
3. **Cuándo no se agenda.** En el pasado, fuera del horario, un domingo si el salón no abre, o con un estilista que no ofrece el servicio (409). La cita debe empezar y también terminar dentro del horario: si el salón cierra a las 7:00 p. m., un corte de 45 minutos a las 6:45 p. m. no se acepta, porque terminaría a las 7:30 p. m.
4. **Sin cruces.** Un estilista no puede atender dos citas a la vez (409). Dos citas se cruzan si una empieza antes de que termine la otra y termina después de que la otra empieza. Si Valentina está con Mateo de 10:00 a 10:45, otra cita a las 10:30 no se acepta, porque él sigue ocupado; una a las 10:45 sí, porque ya terminó. Solo ocupan agenda las citas PENDIENTE y CONFIRMADA.
5. **Cómo nace la cita.** La que crea el salón nace CONFIRMADA, con origen SALON, porque el dueño ya la revisó al crearla. La reserva en línea nace PENDIENTE, con origen EN_LINEA, porque el dueño todavía no la ha revisado.
6. **Cliente.** Al agendar, el cliente se busca por su teléfono dentro del salón y se crea si no existe. El teléfono se guarda solo con dígitos y el signo `+`: si se guardara tal como lo escriben, `300 111 2233` y `300-111-2233` parecerían distintos y la misma persona quedaría creada dos veces.
7. **Disponibilidad.** La calcula Java, nunca la IA, porque la IA se puede equivocar y mostrarle al cliente una hora que ya está ocupada. Java recorre el día desde la apertura, de intervalo en intervalo, y deja solo las horas en las que el servicio cabe completo antes del cierre, no se cruza con otra cita del estilista y no han pasado.
8. **Hora del salón.** "Hoy" y "ahora" se calculan siempre con la hora de Colombia, aunque el servidor esté en otra zona. El reloj de Render va 5 horas adelantado: si en Medellín son las 3:00 p. m., allá son las 8:00 p. m., y Sillón rechazaría una cita para las 5:00 p. m. creyendo que ya pasó.

### 4.4 Estados de la cita

| De | A | Caso real |
|---|---|---|
| PENDIENTE | CONFIRMADA | El dueño revisa la reserva en línea y la confirma |
| PENDIENTE | CANCELADA | El cliente avisa que ya no puede ir, antes de que le confirmen, y el dueño cancela |
| CONFIRMADA | COMPLETADA | Mateo termina el corte de Valentina, y él o el dueño marca la cita |
| CONFIRMADA | CANCELADA | Mateo se enferma el día anterior y no puede atender, así que el dueño cancela |
| CONFIRMADA | NO_ASISTIO | El cliente nunca llegó y no avisó |

- NO_ASISTIO se separa de CANCELADA porque la barbería pierde más: ya no alcanza a ofrecer esa hora a otra persona.
- COMPLETADA, CANCELADA y NO_ASISTIO son finales. Cualquier otro cambio responde 409.
- Un estilista solo cambia sus citas (404 si es de otro) y solo a COMPLETADA o NO_ASISTIO (403 si pide otro estado).

### 4.5 Pagos

1. **Precio.** Lo decide el backend. Quien paga solo pide el plan PRO o el paquete de créditos; nunca envía un precio ni un id de precio, porque podría poner uno muy bajo y Sillón perdería ese dinero.
2. **Ya es PRO.** Si el salón ya tiene el plan PRO, pedir otra suscripción responde 409, antes de llamar a Stripe. Si se permitiera, quedaría con dos suscripciones y le cobrarían doble cada mes por el mismo plan.
3. **Firma.** El webhook es el aviso de pago que envía Stripe. Sillón verifica su firma y, si falta o es falsa, responde 400 y no activa nada. Sin esa revisión, cualquiera podría enviar un aviso falso, como un comprobante de pago falso, y recibir el plan PRO sin pagar.
4. **Una sola vez.** Stripe puede enviar el mismo aviso más de una vez. Sillón guarda el id de cada evento y, si llega repetido, lo ignora. Si lo procesara dos veces, un salón que pagó un paquete de 200 créditos recibiría 400.
5. **Qué recibe el salón.** Cuando Stripe confirma el pago del plan, el salón pasa a PRO, guarda el id de la suscripción y suma 300 créditos a los que ya tenía. El paquete solo suma 200 créditos; no cambia el plan.
6. **Cancelación.** Si la suscripción se cancela, el salón vuelve a GRATIS, pero conserva los créditos que le quedan, porque ya los pagó.

### 4.6 Inteligencia artificial

1. **Créditos.** Se descuenta un crédito cuando la IA responde, aunque la respuesta no se pueda usar, porque ya la generó y el proveedor la cobra. Si ningún proveedor responde, no se descuenta nada. Si el salón no tiene créditos, Sillón responde 402 sin llamar a la IA.
2. **Recordatorio.** Solo se genera para citas PENDIENTE o CONFIRMADA (409 en los demás estados). Java pone los datos exactos (servicio, estilista, fecha, hora, valor y dirección) y la IA solo redacta el mensaje. Una persona lo aprueba y Sillón no lo envía, porque la IA podría escribir mal la hora y el cliente llegaría tarde.
3. **Chatbot.** Responde sobre precios y horarios con los datos reales del salón. No agenda, cambia ni cancela citas: si dijera que una cita quedó reservada, no estaría en la agenda y el cliente llegaría sin cita. En esos casos pasa la conversación a una persona y crea una solicitud de contacto con los mensajes del cliente.
4. **Regla anti-promesas.** No basta con pedirle a la IA que no prometa descuentos, porque un cliente la puede engañar. Por eso Java revisa cada respuesta antes de enviarla. Si menciona descuentos, cupones, algo gratis, promociones o reembolsos, el cliente recibe un mensaje seguro y el caso pasa a una persona, con motivo REGLA_DE_SEGURIDAD. Se acepta bloquear alguna respuesta inocente.
5. **Respuesta en JSON.** La IA responde en JSON y Java revisa que sea válido y esté completo antes de usarlo. Si no sirve, Sillón responde 502; sin esa revisión, el dueño podría recibir un mensaje vacío. Si ningún proveedor de IA responde, el código es 503.
6. **Llaves.** Viven en `secrets.properties` en local y en variables de entorno en Render. Nunca en el código, en Git ni en un prompt, porque quien encuentre una llave podría usarla a nombre de su dueño. Si una se filtra, se revoca y se crea otra: borrarla en un commit nuevo no basta, porque Git guarda la historia.

## 5. Modelo de datos

| Entidad (tabla) | Atributos | Relaciones |
|---|---|---|
| Salon (`salones`) | id, nombre, slug (único), ciudad, direccion, telefono, plan, creditosIa, stripeSuscripcionId, configuracion, fechaCreacion | Tiene usuarios, servicios, clientes, citas y solicitudes |
| ConfiguracionSalon (embebida) | horaApertura, horaCierre, abreDomingos, intervaloMinutos | Parte de Salon |
| Usuario (`usuarios`) | id, nombre, email (único), password, rol, activo | Un salón; muchos servicios (`estilista_servicios`) |
| Servicio (`servicios`) | id, nombre, descripcion, duracionMinutos, precio, activo | Un salón |
| Cliente (`clientes`) | id, nombre, telefono (único por salón) | Un salón |
| Cita (`citas`) | id, inicio, fin, precio, estado, origen, nota, fechaCreacion, fechaActualizacion | Un salón, cliente, estilista y servicio |
| SolicitudContacto (`solicitudes_contacto`) | id, clienteNombre, clienteContacto, mensajes, motivo, estado, fechaCreacion | Un salón |
| EventoStripe (`eventos_stripe`) | id del evento, tipo, fechaProcesado | Ninguna |

| Enum | Valores |
|---|---|
| Plan | GRATIS, PRO |
| Rol | DUENO, ESTILISTA, ADMIN |
| EstadoCita | PENDIENTE, CONFIRMADA, COMPLETADA, CANCELADA, NO_ASISTIO |
| OrigenCita | SALON, EN_LINEA |
| TipoCompra | SUSCRIPCION_PRO, PAQUETE_CREDITOS |
| MotivoSolicitud | PEDIDO_POR_IA, REGLA_DE_SEGURIDAD |
| EstadoSolicitud | PENDIENTE, ATENDIDA |

## 6. Contrato de la API

Fechas `AAAA-MM-DD`; fecha y hora `AAAA-MM-DDTHH:mm:ss`; horas `HH:mm` al enviar y `HH:mm:ss` al recibir. Las rutas privadas usan la cabecera `Authorization: Bearer <token>`.

### 6.1 Formato de error

Todo error responde con `codigo`, `error`, `mensaje` y `fecha`. En validaciones, `mensaje` nombra los campos que fallaron, separados por punto y coma.

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos, JSON mal formado, parámetro faltante o firma de webhook inválida |
| 401 | Sin token, token inválido o credenciales incorrectas |
| 402 | Límite del plan GRATIS o salón sin créditos |
| 403 | El rol no tiene permiso, o el estilista pide un estado que no le corresponde |
| 404 | No existe o es de otro salón |
| 409 | Choca con una regla de negocio |
| 502 | Stripe o la IA respondieron algo que no se pudo usar |
| 503 | Ningún proveedor de IA está disponible |

### 6.2 Rutas

**Autenticación (público)**

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/auth/registro` | salonNombre (máx. 100), ciudad (60), direccion (150), telefono (30), nombre (100), email, password (8 a 72) | 201: token, tipo, expiraEnMinutos, usuarioId, nombre, rol, salonId, salonSlug · 400 · 409 |
| `POST /api/auth/login` | email, password | 200: el mismo objeto · 401 |

**Mi salón (DUENO)**

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/salon` | — | 200: id, nombre, slug, ciudad, direccion, telefono, plan, creditosIa, configuracion (horaApertura, horaCierre, abreDomingos, intervaloMinutos), fechaCreacion |
| `PUT /api/salon/configuracion` | horaApertura, horaCierre, abreDomingos, intervaloMinutos; todos obligatorios | 200: salón actualizado · 400 · 409 |

**Servicios**

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/servicios` (DUENO) | nombre (máx. 80), descripcion (opcional, 300), duracionMinutos, precio, activo (opcional, `true`) | 201: id, nombre, descripcion, duracionMinutos, precio, activo · 400 |
| `GET /api/servicios` (DUENO, ESTILISTA) | — | 200: lista |
| `PUT /api/servicios/{id}` (DUENO) | Lo mismo que el POST | 200 · 400 · 404 |

**Estilistas y clientes (DUENO)**

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/estilistas` | nombre, email, password (8 a 72), servicioIds (al menos uno) | 201: id, nombre, email, activo, servicios (nombres) · 400 · 402 · 404 · 409 |
| `GET /api/estilistas` | — | 200: lista |
| `GET /api/clientes` | — | 200: id, nombre, telefono |

**Agenda**

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/citas` (DUENO) | clienteNombre, clienteTelefono (7 a 30), servicioId, estilistaId, inicio, nota (opcional, 300) | 201: cita · 400 · 404 · 409 |
| `GET /api/citas?fecha=` (DUENO, ESTILISTA) | fecha opcional; por defecto, hoy | 200: citas del día ordenadas por hora |
| `PATCH /api/citas/{id}/estado` (DUENO, ESTILISTA) | estado | 200: cita · 400 · 403 · 404 · 409 |
| `POST /api/citas/{id}/recordatorio` (DUENO) | — | 200: citaId, telefonoCliente, mensaje, creditosRestantes, factura · 402 · 404 · 409 · 502 · 503 |

- **Cita:** id, inicio, fin, estado, origen, precio, servicioId, servicioNombre, estilistaId, estilistaNombre, clienteNombre, clienteTelefono, nota, fechaCreacion, fechaActualizacion.
- **Factura:** proveedor, modelo, tokensEntrada, tokensSalida, costoEstimadoUsd, milisegundos.

**Público, por slug del salón**

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/publico/salones/{slug}` | — | 200: nombre, slug, ciudad, direccion, telefono, horario (texto), servicios activos, estilistas (id, nombre, servicioIds); nunca correos · 404 |
| `GET /api/publico/salones/{slug}/disponibilidad` | servicioId, estilistaId, fecha; todos obligatorios | 200: fecha, servicio, estilista, duracionMinutos, horariosLibres · 400 · 404 · 409 |
| `POST /api/publico/salones/{slug}/reservas` | Lo mismo que `POST /api/citas` | 201: cita PENDIENTE y EN_LINEA · 400 · 404 · 409 |
| `POST /api/publico/salones/{slug}/chat` | clienteNombre, clienteContacto (máx. 120), historial (1 a 20 turnos con rol CLIENTE o ASISTENTE y texto, máx. 500) | 200: respuesta, escalado, solicitudId (o null), factura · 400 · 402 · 404 · 502 · 503 |

**Solicitudes (DUENO)**

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/solicitudes` | — | 200: id, clienteNombre, clienteContacto, mensajes, motivo, estado, fechaCreacion; las más recientes primero |
| `PATCH /api/solicitudes/{id}/atendida` | — | 200 · 404 · 409 si ya estaba atendida |

**Pagos**

| Ruta | Recibe | Responde |
|---|---|---|
| `POST /api/pagos/suscripcion` (DUENO) | — | 200: tipo (SUSCRIPCION_PRO), sesionId, urlPago · 409 · 502 |
| `POST /api/pagos/creditos` (DUENO) | — | 200: tipo (PAQUETE_CREDITOS), sesionId, urlPago · 502 |
| `POST /api/pagos/webhook` (Stripe) | Evento y cabecera `Stripe-Signature` | 200: recibido, procesado · 400 |
| `GET /api/pagos/resultado?estado=` (público) | exito o cancelado | 200: mensaje |

**Administración (ADMIN)**

| Ruta | Recibe | Responde |
|---|---|---|
| `GET /api/admin/salones` | — | 200: todos los salones · 403 para otros roles |

## 7. Fuera de alcance

- Enviar mensajes reales por WhatsApp o correo.
- Recordatorios automáticos programados y reportes.
- Pagos del cliente final al salón.
- Interfaz gráfica: el cliente de la API es Postman.
