# SPEC · Sillón

Fuente de verdad del proyecto. Si el código y esta SPEC no coinciden, se corrige el código (o se discute la regla, nunca se cambia en silencio).

## Problema

Las barberías y salones de belleza agendan por WhatsApp, en un cuaderno o de memoria. Se cruzan citas del mismo estilista, el cliente olvida la cita y la silla queda vacía, y nadie responde precios ni horarios fuera del horario de atención.

Sillón es un SaaS multi-inquilino: una sola API y una sola base de datos atienden a muchos salones, y cada dato pertenece a uno de ellos. Ningún salón puede ver los datos de otro.

## Roles

| Rol | Quién es | Qué puede hacer |
|---|---|---|
| Público (sin token) | Cliente final | Ver el catálogo del salón, consultar disponibilidad, reservar en línea y conversar con el asistente |
| `DUENO` | Dueño del salón | Configura su salón, crea servicios y estilistas, ve clientes, agenda citas, pide recordatorios con IA, paga el plan PRO o créditos y atiende solicitudes del chatbot |
| `ESTILISTA` | Empleado del salón | Ve los servicios del salón y solo sus citas; puede marcarlas COMPLETADA o NO_ASISTIO |
| `ADMIN` | Equipo de Sillón | Ve todos los salones. El primer ADMIN se crea registrando una cuenta normal y cambiando su rol en la base de datos |

## Planes

| Producto | Pago en Stripe | Qué da |
|---|---|---|
| GRATIS | Ninguno (al registrarse) | Máximo 2 estilistas y 10 créditos de IA |
| PRO | Suscripción mensual (15 USD) | Estilistas sin límite y +300 créditos al activarse |
| Paquete de créditos | Pago único (5 USD) | +200 créditos |

Un crédito = una respuesta de la IA. Si un salón usara la IA sin límite, Sillón pagaría los tokens y perdería dinero.

## Reglas de negocio

### Salones y cuentas
1. **Aislamiento**: todo se filtra por el salón del usuario autenticado. Pedir un dato de otro salón responde 404, como si no existiera.
2. **Registro**: crea el salón y su dueño en una sola transacción, plan GRATIS, 10 créditos y horario por defecto (8:00 a 19:00, sin domingos, intervalo de 30 minutos).
3. **Correo único** en toda la plataforma (dueños y estilistas). Se guarda en minúsculas y sin espacios. Repetido: 409.
4. **Slug**: se genera del nombre (sin tildes, minúsculas, todo lo que no sea letra o número pasa a guion, sin guiones en los extremos). Si existe se agrega `-2`, `-3`… "Barbería La Navaja" → `barberia-la-navaja`.
5. **Horario**: la apertura debe ser anterior al cierre (409). El intervalo va de 15 a 60 minutos (400).
6. **Login**: credenciales incorrectas responden 401 con un mensaje genérico, sin decir qué falló.

### Catálogo y equipo
1. Un servicio dura entre 15 y 480 minutos y cuesta un entero de pesos mayor que cero (400).
2. Un estilista ofrece uno o más servicios de su mismo salón. Un servicio de otro salón: 404.
3. **Orden de validación al crear un estilista**: primero el límite del plan (402), luego el correo (409) y por último los servicios (404). El límite va primero porque es lo más barato de verificar y porque, si el salón no puede tener más estilistas, el resto de datos ya no importa.
4. En GRATIS, el tercer estilista responde 402. En PRO no hay límite.

### Agenda
1. La cita dura exactamente lo que dura su servicio: Java calcula el fin.
2. La cita copia el precio del servicio al agendar; si el precio cambia después, la cita conserva el suyo.
3. No se agenda en el pasado, fuera del horario, un domingo si el salón no abre, ni con un estilista que no ofrece el servicio: 409.
4. **Sin cruces**: un estilista no puede tener dos citas que ocupen agenda y se crucen (PENDIENTE y CONFIRMADA ocupan agenda): 409. Dos citas se cruzan si `inicioA < finB` y `finA > inicioB`; una cita que termina a las 10:45 no se cruza con otra que empieza a las 10:45.
5. La cita del salón nace CONFIRMADA (origen SALON); la reserva en línea nace PENDIENTE (origen EN_LINEA).
6. El cliente se busca por teléfono dentro del salón; si no existe, se crea. El teléfono se guarda solo con dígitos y `+`. El cliente se crea solo si la cita pasa todas las validaciones.
7. **Orden al agendar**: servicio activo del salón → estilista activo del salón que ofrece el servicio → fin calculado → no en el pasado → dentro del horario → sin cruce → buscar o crear cliente, copiar precio y guardar.
8. **Disponibilidad**: la calcula Java, nunca la IA. Son las horas de inicio, de intervalo en intervalo desde la apertura, en las que el servicio cabe completo antes del cierre, sin cruzarse con otra cita del estilista y nunca en el pasado.
9. "Hoy" y "ahora" se calculan con la zona horaria de Colombia (`America/Bogota`) mediante un `Clock`, aunque el servidor esté en UTC.

### Transiciones de estado de una cita

| Desde | Hacia | Caso real |
|---|---|---|
| PENDIENTE | CONFIRMADA | El salón confirma la reserva en línea |
| PENDIENTE | CANCELADA | El cliente avisa que no puede ir antes de confirmar |
| CONFIRMADA | COMPLETADA | El cliente fue atendido |
| CONFIRMADA | CANCELADA | El cliente cancela con anticipación |
| CONFIRMADA | NO_ASISTIO | El cliente nunca llegó |

COMPLETADA, CANCELADA y NO_ASISTIO son finales. Cualquier otra transición: 409.
Un estilista solo cambia sus citas (la de otro estilista: 404) y solo a COMPLETADA o NO_ASISTIO (otra cosa: 403). Orden: buscar la cita en el salón (404) → si es estilista, que sea suya (404) y destino permitido (403) → transición válida (409).

### Pagos
1. El backend decide el precio: el cliente solo pide "plan PRO" o "paquete de créditos", nunca envía un precio ni un id de precio.
2. Si el salón ya es PRO, pedir otra vez la suscripción responde 409 antes de llamar a Stripe.
3. El webhook verifica la firma de Stripe. Sin firma o con firma falsa: 400.
4. Cada evento se procesa una sola vez: se guarda su id y, si llega repetido, se ignora (`procesado: false`).
5. `checkout.session.completed` pagado: PRO → plan PRO, guarda el id de la suscripción y suma 300 créditos; paquete → suma 200 créditos. `customer.subscription.deleted`: el salón vuelve a GRATIS y conserva sus créditos.
6. Procesar el evento y guardarlo van en una sola transacción: si algo falla no queda nada y Stripe lo reintenta.

### Inteligencia artificial
1. Un crédito por respuesta. Orden: validar lo que no depende de la IA → verificar créditos (0 créditos: 402 y la IA no se llama) → cargar el prompt y llamar a la IA → consumir el crédito → leer y validar el JSON → aplicar reglas y responder.
2. El crédito se consume con una sola actualización que resta 1 solo si quedan créditos (nunca negativos con peticiones simultáneas).
3. **Recordatorio**: solo para citas PENDIENTE o CONFIRMADA (otra: 409, sin gastar créditos). Java arma los datos verificados (servicio, estilista, fecha, hora, valor y dirección); la IA solo redacta. Una persona lo aprueba: Sillón no lo envía. Mensaje vacío o de más de 700 caracteres: 502.
4. **Chatbot**: responde con el catálogo real del salón. No agenda, no cambia ni cancela citas: escala y crea una solicitud de contacto con los mensajes del cliente (máximo 2000 caracteres).
5. **Regla anti-promesas en Java**: si la respuesta menciona descuento, cupón, gratis, promoción o reembolso, el cliente recibe un mensaje seguro fijo y se crea la solicitud con motivo REGLA_DE_SEGURIDAD. El falso positivo se acepta a propósito.
6. Toda respuesta de la IA se pide en JSON y se valida. JSON inválido o incompleto: 502. Ningún proveedor responde: 503.
7. Ninguna llamada a la IA va dentro de una transacción de base de datos.
8. Las llaves viven en `secrets.properties` (local) o en variables de entorno (Render). Nunca en el código, en Git ni en un prompt.

## Contrato de la API

Formato de fechas: `AAAA-MM-DD`; fecha y hora: `AAAA-MM-DDTHH:mm:ss`; horas `HH:mm` al enviar (se devuelven `HH:mm:ss`). Precios en pesos enteros.

Formato único de error (incluidos 401 y 403): `codigo`, `error`, `mensaje`, `fecha`. En validación, `mensaje` lista los campos que fallaron separados por punto y coma.

| Método | Ruta | Rol | Respuestas |
|---|---|---|---|
| POST | /api/auth/registro | Público | 201 · 400 · 409 |
| POST | /api/auth/login | Público | 200 · 401 |
| GET | /api/salon | DUENO | 200 |
| PUT | /api/salon/configuracion | DUENO | 200 · 400 · 409 |
| POST | /api/servicios | DUENO | 201 · 400 |
| GET | /api/servicios | DUENO, ESTILISTA | 200 |
| PUT | /api/servicios/{id} | DUENO | 200 · 400 · 404 |
| POST | /api/estilistas | DUENO | 201 · 400 · 402 · 404 · 409 |
| GET | /api/estilistas | DUENO | 200 |
| GET | /api/clientes | DUENO | 200 |
| POST | /api/citas | DUENO | 201 · 400 · 404 · 409 |
| GET | /api/citas?fecha= | DUENO, ESTILISTA | 200 (estilista: solo las suyas) |
| PATCH | /api/citas/{id}/estado | DUENO, ESTILISTA | 200 · 400 · 403 · 404 · 409 |
| POST | /api/citas/{id}/recordatorio | DUENO | 200 · 402 · 404 · 409 · 502 · 503 |
| GET | /api/publico/salones/{slug} | Público | 200 · 404 |
| GET | /api/publico/salones/{slug}/disponibilidad | Público | 200 · 400 · 404 · 409 |
| POST | /api/publico/salones/{slug}/reservas | Público | 201 · 400 · 404 · 409 |
| POST | /api/publico/salones/{slug}/chat | Público | 200 · 400 · 402 · 404 · 502 · 503 |
| GET | /api/solicitudes | DUENO | 200 |
| PATCH | /api/solicitudes/{id}/atendida | DUENO | 200 · 404 · 409 |
| POST | /api/pagos/suscripcion | DUENO | 200 · 409 · 502 |
| POST | /api/pagos/creditos | DUENO | 200 · 502 |
| POST | /api/pagos/webhook | Stripe | 200 · 400 |
| GET | /api/pagos/resultado?estado= | Público | 200 |
| GET | /api/admin/salones | ADMIN | 200 · 403 |

Campos de cada respuesta: los de la sección 4 del enunciado (por ejemplo la cita: `id, inicio, fin, estado, origen, precio, servicioId, servicioNombre, estilistaId, estilistaNombre, clienteNombre, clienteTelefono, nota, fechaCreacion, fechaActualizacion`; la factura de la IA: `proveedor, modelo, tokensEntrada, tokensSalida, costoEstimadoUsd, milisegundos`).

## Fuera de alcance
- Enviar mensajes reales por WhatsApp o correo.
- Recordatorios automáticos programados y reportes.
- Pagos del cliente final al salón (exigiría Stripe Connect).
- Interfaz gráfica: el cliente de la API es Postman.
