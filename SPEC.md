# SPEC · Sillón

## 1. El problema

Muchas barberías y salones agendan por WhatsApp, en un cuaderno o de memoria. Se pierden reservas, se cruzan citas, el cliente olvida la suya y nadie responde preguntas fuera de horario. Una silla vacía es plata que no se recupera.

Sillón es un SaaS multi-inquilino: una sola API y una sola base de datos para muchos salones, donde ninguno ve los datos de otro. Permite reservar solo horarios libres, evita cruces, redacta recordatorios con IA y responde preguntas con un chatbot.

## 2. Roles

| Acción | Público | DUENO | ESTILISTA | ADMIN |
|---|---|---|---|---|
| Registrarse e iniciar sesión | Sí | Sí | Sí | Sí |
| Ver catálogo y disponibilidad, reservar, chatear | Sí | Sí | Sí | Sí |
| Ver y configurar su salón | No | Sí | No | No |
| Crear y editar servicios | No | Sí | No | No |
| Ver servicios del salón | No | Sí | Sí | No |
| Crear y ver estilistas, ver clientes | No | Sí | No | No |
| Crear citas y pedir recordatorios | No | Sí | No | No |
| Ver la agenda | No | Todo el salón | Solo la suya | No |
| Cambiar estado de una cita | No | Transiciones válidas | Las suyas, a COMPLETADA o NO_ASISTIO | No |
| Pagar y ver solicitudes | No | Sí | No | No |
| Ver todos los salones | No | No | No | Sí |

## 3. Planes

| Producto | Pago | Qué da |
|---|---|---|
| GRATIS | Ninguno | 2 estilistas y 10 créditos de IA |
| PRO | Suscripción mensual | Estilistas sin límite y 300 créditos al activarse |
| Paquete | Pago único | 200 créditos |

Un crédito es una respuesta de la IA.

## 4. Reglas de negocio

### Salones y cuentas
- Todo dato pertenece a un salón. Pedir algo de otro salón responde 404.
- El registro crea salón y dueño a la vez: plan GRATIS, 10 créditos, 08:00 a 19:00, sin domingos, intervalo de 30 minutos.
- El correo es único en toda la plataforma (409).
- El slug sale del nombre, en minúsculas, sin tildes y con guiones. Si se repite, se agrega un número.
- La apertura debe ser antes del cierre (409). El intervalo va de 15 a 60 minutos (400).

### Catálogo y equipo
- Un servicio dura de 15 a 480 minutos y su precio es un entero mayor que cero (400).
- Un estilista ofrece uno o más servicios de su salón. Uno ajeno responde 404.
- En GRATIS, el tercer estilista responde 402.

### Agenda
- La cita dura lo que dura el servicio y conserva el precio del momento de agendar.
- No se agenda en el pasado, fuera de horario, en domingo cerrado ni con un estilista que no ofrece el servicio (409).
- Un estilista no puede tener citas PENDIENTE o CONFIRMADA cruzadas (409). Terminar a las 10:45 y empezar a las 10:45 no es cruce.
- Cita creada por el salón: CONFIRMADA y origen SALON. Reserva en línea: PENDIENTE y EN_LINEA.
- El cliente se busca por teléfono dentro del salón; si no existe, se crea. Solo se guardan dígitos y +.
- La disponibilidad la calcula Java: cada intervalo desde la apertura, si el servicio cabe antes del cierre, sin cruces y no en el pasado.
- "Hoy" y "ahora" usan la zona America/Bogota.

### Estados de la cita

| Desde | Hacia |
|---|---|
| PENDIENTE | CONFIRMADA, CANCELADA |
| CONFIRMADA | COMPLETADA, CANCELADA, NO_ASISTIO |

COMPLETADA, CANCELADA y NO_ASISTIO son finales. Otra transición responde 409. El estilista que toca una cita ajena recibe 404; si intenta un estado distinto de COMPLETADA o NO_ASISTIO, 403.

### Pagos
- El backend decide el precio.
- Pedir PRO siendo PRO responde 409.
- El webhook verifica la firma (400) y procesa cada evento una sola vez.
- Pago PRO: pasa a PRO, guarda la suscripción y suma 300. Paquete: suma 200. Suscripción cancelada: vuelve a GRATIS y conserva créditos.

### Inteligencia artificial
- Sin créditos responde 402 y no se llama a la IA. El crédito se descuenta cuando la IA responde.
- Recordatorio solo para citas PENDIENTE o CONFIRMADA (409). Java arma los datos, la IA redacta y una persona aprueba; no se envía.
- El chatbot usa el catálogo real. No agenda, cambia ni cancela: escala y crea una solicitud.
- Si la respuesta menciona descuentos, cupones, algo gratis, promociones o reembolsos, se envía un mensaje seguro y se escala (REGLA_DE_SEGURIDAD).
- La IA responde en JSON validado. JSON inválido: 502. Sin proveedor disponible: 503.
- Las llaves van en secrets.properties o en variables de entorno, nunca en el código, Git o un prompt.

## 5. Contrato de la API

Fechas `AAAA-MM-DD`, fecha y hora `AAAA-MM-DDTHH:mm:ss`, horas `HH:mm`. Precios enteros en pesos.

Error único: `codigo`, `error`, `mensaje`, `fecha`.

### Autenticación (público)
| Ruta | Recibe | Responde |
|---|---|---|
| POST /api/auth/registro | salonNombre (100), ciudad (60), direccion (150), telefono (30), nombre (100), email, password (8 a 72) | 201: token, tipo "Bearer", expiraEnMinutos, usuarioId, nombre, rol, salonId, salonSlug. 400, 409 |
| POST /api/auth/login | email, password | 200: igual al registro. 401 |

### Salón, servicios, estilistas y clientes
| Ruta | Recibe | Responde |
|---|---|---|
| GET /api/salon (DUENO) | | 200: id, nombre, slug, ciudad, direccion, telefono, plan, creditosIa, configuracion, fechaCreacion |
| PUT /api/salon/configuracion (DUENO) | horaApertura, horaCierre, abreDomingos, intervaloMinutos (obligatorios) | 200, 400, 409 |
| POST /api/servicios (DUENO) | nombre (80), descripcion (opcional, 300), duracionMinutos, precio, activo (opcional, true) | 201: id y esos campos. 400 |
| GET /api/servicios (DUENO, ESTILISTA) | | 200: lista |
| PUT /api/servicios/{id} (DUENO) | igual al POST | 200, 400, 404 |
| POST /api/estilistas (DUENO) | nombre, email, password (8 a 72), servicioIds (mínimo 1) | 201: id, nombre, email, activo, servicios (nombres). 400, 402, 404, 409 |
| GET /api/estilistas (DUENO) | | 200: lista |
| GET /api/clientes (DUENO) | | 200: id, nombre, telefono |

### Agenda
La cita devuelve: id, inicio, fin, estado, origen, precio, servicioId, servicioNombre, estilistaId, estilistaNombre, clienteNombre, clienteTelefono, nota, fechaCreacion, fechaActualizacion.

| Ruta | Recibe | Responde |
|---|---|---|
| POST /api/citas (DUENO) | clienteNombre, clienteTelefono (7 a 30), servicioId, estilistaId, inicio, nota (opcional, 300) | 201, 400, 404, 409 |
| GET /api/citas?fecha= (DUENO, ESTILISTA) | fecha opcional (hoy) | 200: ordenadas por hora |
| PATCH /api/citas/{id}/estado (DUENO, ESTILISTA) | estado | 200, 400, 403, 404, 409 |
| POST /api/citas/{id}/recordatorio (DUENO) | | 200: citaId, telefonoCliente, mensaje, creditosRestantes, factura. 402, 404, 409, 502, 503 |

Factura: proveedor, modelo, tokensEntrada, tokensSalida, costoEstimadoUsd, milisegundos.

### Público: /api/publico/salones/{slug}
| Ruta | Recibe | Responde |
|---|---|---|
| GET (base) | | 200: nombre, slug, ciudad, direccion, telefono, horario (texto), servicios activos, estilistas (id, nombre, servicioIds). Sin correos. 404 |
| GET /disponibilidad | servicioId, estilistaId, fecha | 200: fecha, servicio, estilista, duracionMinutos, horariosLibres. 400, 404, 409 |
| POST /reservas | igual a POST /api/citas | 201, 400, 404, 409 |
| POST /chat | clienteNombre, clienteContacto (120), historial de 1 a 20 turnos con rol (CLIENTE o ASISTENTE) y texto (500) | 200: respuesta, escalado, solicitudId, factura. 400, 402, 404, 502, 503 |

### Solicitudes, pagos y administración
| Ruta | Responde |
|---|---|
| GET /api/solicitudes (DUENO) | 200: id, clienteNombre, clienteContacto, mensajes, motivo, estado, fechaCreacion; recientes primero |
| PATCH /api/solicitudes/{id}/atendida (DUENO) | 200, 404, 409 |
| POST /api/pagos/suscripcion (DUENO) | 200: tipo SUSCRIPCION_PRO, sesionId, urlPago. 409, 502 |
| POST /api/pagos/creditos (DUENO) | 200: tipo PAQUETE_CREDITOS, sesionId, urlPago. 502 |
| POST /api/pagos/webhook (firma Stripe-Signature) | 200: recibido, procesado. 400 |
| GET /api/pagos/resultado?estado=exito o cancelado (público) | 200: mensaje |
| GET /api/admin/salones (ADMIN) | 200: todos los salones. 403 |

## 6. Fuera de alcance

- Envío real por WhatsApp o correo.
- Recordatorios programados y reportes.
- Pagos del cliente final al salón.
- Interfaz gráfica.