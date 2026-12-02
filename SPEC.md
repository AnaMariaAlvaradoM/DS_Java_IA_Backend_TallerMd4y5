# SPEC · Sillón

## 1. Problema
Las barberías y salones agendan por WhatsApp, cuaderno o memoria: citas cruzadas, clientes que olvidan la cita, preguntas de precios sin responder. Sillón es un SaaS multi-inquilino (cada salón es un inquilino) que ofrece agenda en línea sin cruces, recordatorios redactados con IA y un asistente virtual.

## 2. Roles
| Rol | Qué es |
|-----|--------|
| DUENO | Dueño del salón: configura, crea servicios y estilistas, agenda, paga, usa la IA |
| ESTILISTA | Ve solo su agenda y marca sus citas COMPLETADA o NO_ASISTIO |
| ADMIN | Equipo de Sillón: ve todos los salones |
| Público | Cliente final sin cuenta: ve catálogo, disponibilidad, reserva y chatea |

## 3. Planes y créditos
- GRATIS: máximo 2 estilistas, 10 créditos de IA al registrarse.
- PRO (suscripción mensual): estilistas sin límite, +300 créditos al activarse.
- Paquete (pago único): +200 créditos.
- 1 crédito = 1 respuesta de la IA. Sin créditos: 402 y la IA no se llama.
- Si se cancela PRO, el salón vuelve a GRATIS y conserva sus créditos.

## 4. Reglas de negocio (con mis palabras)

### Salones y cuentas
1. Aislamiento: cada dato pertenece a un salón; si alguien pide un dato de otro salón, responde 404 como si no existiera.
2. Registro: crea salón y dueño juntos, plan GRATIS, 10 créditos y horario por defecto (8:00 a 19:00, sin domingos, intervalo de 30 min).
3. El correo es único en toda la plataforma, también para estilistas: 409. Se guarda en minúsculas y sin espacios.
4. Slug: del nombre, minúsculas, sin tildes, guiones en lugar de símbolos y espacios; si existe, sufijo -2, -3…
5. Horario: apertura anterior al cierre (409); intervalo entre 15 y 60 (400).

### Catálogo y equipo
1. Servicio: 15 a 480 minutos; precio entero mayor que 0 (400 si no).
2. Un estilista ofrece uno o más servicios de su propio salón; servicio de otro salón: 404.
3. Límite del plan: en GRATIS, el tercer estilista da 402. En PRO no hay límite.
4. **Orden de validación al crear estilista: (1) límite del plan → 402, (2) correo único → 409, (3) servicios del salón → 404.**
   El límite va primero porque no depende de los datos enviados, es la comprobación más barata (un conteo) y si el salón no puede tener más estilistas, ningún dato corregido lo arreglaría; así no se gastan consultas ni se revela información sobre correos o servicios.

### Agenda
1. La cita dura lo que dura su servicio; el fin lo calcula el sistema.
2. La cita guarda el precio del servicio al momento de agendar y no cambia si el servicio cambia después.
3. No se agenda en el pasado, fuera de horario, en domingo si el salón no abre, ni con un estilista que no ofrece el servicio: 409.
4. Sin cruces: un estilista no puede tener dos citas que se solapen. Ocupan agenda PENDIENTE y CONFIRMADA. 409.
5. Cita creada por el salón: CONFIRMADA / SALON. Reserva en línea: PENDIENTE / EN_LINEA.
6. El cliente se busca por teléfono dentro del salón; si no existe se crea. El teléfono se guarda solo con dígitos y "+".
7. Transiciones (ver tabla). Cualquier otra: 409.
8. El estilista solo cambia sus citas (de otro: 404) y solo a COMPLETADA o NO_ASISTIO (otro destino: 403).
9. Disponibilidad: la calcula Java, nunca la IA. Horas de inicio cada intervalo desde la apertura, donde el servicio cabe completo antes del cierre, sin cruzar citas del estilista y nunca en el pasado.
10. "Hoy" y "ahora" usan la zona America/Bogota con un `Clock`, aunque el servidor esté en UTC.

**Cruce:** dos intervalos se cruzan si `inicioA < finB` y `finA > inicioB`. Una cita que termina a las 10:45 no cruza con otra que empieza a las 10:45.

**Orden de validación al agendar:** servicio existe y activo → estilista existe, activo y ofrece el servicio → calcular fin → no está en el pasado → cumple horario → sin cruce → buscar/crear cliente, copiar precio, guardar.

### Tabla de transiciones
| De | A | Caso real |
|----|---|-----------|
| PENDIENTE | CONFIRMADA | El salón acepta la reserva en línea |
| PENDIENTE | CANCELADA | El cliente o el salón anula antes de confirmar |
| CONFIRMADA | COMPLETADA | El servicio se prestó |
| CONFIRMADA | CANCELADA | El cliente avisa que no podrá ir |
| CONFIRMADA | NO_ASISTIO | El cliente nunca llegó |

COMPLETADA, CANCELADA y NO_ASISTIO son estados finales. Ocupan agenda: PENDIENTE y CONFIRMADA.

### Pagos
1. El backend decide el precio; el cliente solo pide "suscripción PRO" o "paquete de créditos".
2. Si el salón ya es PRO, pedir la suscripción otra vez: 409 (antes de llamar a Stripe).
3. El webhook verifica la firma de Stripe; sin firma o falsa: 400. Se lee el cuerpo como texto plano.
4. Cada evento se procesa una sola vez (se guarda su id; repetido se ignora).
5. Pago PRO: salón a PRO, guarda id de suscripción, +300 créditos. Paquete: +200. Suscripción cancelada: vuelve a GRATIS conservando créditos.
6. Todo el procesamiento del webhook va en una transacción.

### Inteligencia artificial
1. Un crédito por respuesta. Orden: validar lo que no depende de la IA → verificar créditos → cargar prompt y llamar a la IA → consumir crédito → leer y validar JSON → aplicar reglas y responder.
2. El crédito se consume con una sola actualización atómica (resta 1 solo si quedan).
3. Nunca se llama a la IA dentro de una transacción de base de datos.
4. Recordatorio: solo citas PENDIENTE o CONFIRMADA (409). Java arma los datos verificados; la IA solo redacta. Una persona lo aprueba; Sillón no lo envía. Mensaje obligatorio, no vacío, máx. 700 caracteres (502 si no).
5. Chatbot: responde con el catálogo real de la base de datos; no agenda, cambia ni cancela; en esos casos escala y crea una solicitud de contacto.
6. Regla anti-promesas en Java: si la respuesta contiene descuento, cupón/cupon, gratis, promoción/promocion o reembols (sin importar mayúsculas), el cliente recibe un mensaje seguro fijo y se crea solicitud con motivo REGLA_DE_SEGURIDAD. Se acepta el falso positivo.
7. Respuestas de IA en JSON validado: inválido o incompleto → 502; ningún proveedor disponible → 503.
8. Llaves solo en secrets.properties o variables de entorno; nunca en código, Git ni prompts.

## 5. Modelo de datos (resumen)
Salon (con ConfiguracionSalon embebida), Usuario, Servicio, Cliente (teléfono único por salón), Cita, SolicitudContacto, EventoStripe.
Enums (EnumType.STRING, sin tildes): Plan, Rol, EstadoCita, OrigenCita, TipoCompra, MotivoSolicitud, EstadoSolicitud.

## 6. Permisos
| Acción | Público | DUENO | ESTILISTA | ADMIN |
|--------|:---:|:---:|:---:|:---:|
| Registro y login | Sí | Sí | Sí | Sí |
| Catálogo, disponibilidad, reservar, chatear | Sí | Sí | Sí | Sí |
| Ver y configurar salón | No | Sí | No | No |
| Crear/editar servicios | No | Sí | No | No |
| Ver servicios | No | Sí | Sí | No |
| Crear/ver estilistas, ver clientes | No | Sí | No | No |
| Crear citas, pedir recordatorio | No | Sí | No | No |
| Ver agenda | No | Todas | Solo las suyas | No |
| Cambiar estado de cita | No | Cualquier transición válida | Solo suyas → COMPLETADA / NO_ASISTIO | No |
| Pagar PRO/créditos, ver solicitudes | No | Sí | No | No |
| Ver todos los salones | No | No | No | Sí |

## 7. Contrato de la API
Formato de error único: `{ codigo, error, mensaje, fecha }` (incluye 401 y 403).
Fechas `AAAA-MM-DD`, fecha y hora `AAAA-MM-DDTHH:mm:ss`, horas `HH:mm`. Precios enteros en COP.

| Método y ruta | Acceso |
|---|---|
| POST /api/auth/registro · POST /api/auth/login | Público |
| GET /api/salon · PUT /api/salon/configuracion | DUENO |
| POST /api/servicios · PUT /api/servicios/{id} | DUENO |
| GET /api/servicios | DUENO, ESTILISTA |
| POST /api/estilistas · GET /api/estilistas · GET /api/clientes | DUENO |
| POST /api/citas · POST /api/citas/{id}/recordatorio | DUENO |
| GET /api/citas?fecha= · PATCH /api/citas/{id}/estado | DUENO, ESTILISTA |
| GET /api/publico/salones/{slug} | Público |
| GET /api/publico/salones/{slug}/disponibilidad?servicioId=&estilistaId=&fecha= | Público |
| POST /api/publico/salones/{slug}/reservas · POST …/chat | Público |
| GET /api/solicitudes · PATCH /api/solicitudes/{id}/atendida | DUENO |
| POST /api/pagos/suscripcion · POST /api/pagos/creditos | DUENO |
| POST /api/pagos/webhook · GET /api/pagos/resultado?estado= | Público (webhook con firma) |
| GET /api/admin/salones | ADMIN |

Códigos: 400 inválido/firma · 401 sin token o credenciales · 402 límite de plan o sin créditos · 403 sin permiso · 404 no existe/otro salón · 409 regla de negocio · 502 Stripe/IA inutilizable · 503 sin proveedor de IA.

(Los campos exactos de cada petición y respuesta están en la sección 4 del documento oficial del proyecto.)

## 8. Fuera de alcance
- Envío real de WhatsApp o correo.
- Recordatorios automáticos programados y reportes.
- Pagos del cliente final al salón (Stripe Connect).
- Interfaz gráfica.
