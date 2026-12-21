# SPEC.md · Sillón

## 1. Propósito

Sillón es una plataforma SaaS multiinquilino para barberías y salones de belleza. Permite administrar salones, empleados, servicios, clientes, citas, pagos, créditos de inteligencia artificial, recordatorios y consultas de clientes.

Cada salón funciona como un inquilino independiente dentro de la plataforma. Los datos de un salón nunca pueden ser consultados ni modificados por usuarios de otro salón.

El sistema es un backend REST construido con Java, Spring Boot y Maven. No incluye una interfaz gráfica. La API se documenta con Swagger, se prueba con Postman y se despliega en Render con una base de datos PostgreSQL alojada en Supabase.

---

## 2. Problema que resuelve

Muchas barberías y salones gestionan sus citas mediante WhatsApp, cuadernos o memoria. Esto ocasiona:

- Citas cruzadas para un mismo estilista.
- Reservas fuera del horario del salón.
- Horas desocupadas por clientes que olvidan sus citas.
- Dificultad para responder consultas de precios y horarios.
- Falta de separación entre la información de distintos negocios.
- Trabajo manual para confirmar citas y responder preguntas repetitivas.

Sillón centraliza esta operación y garantiza mediante código las reglas de agenda, aislamiento, permisos, pagos y consumo de créditos de IA.

---

## 3. Alcance

Sillón debe permitir:

- Registrar un salón junto con su dueño.
- Iniciar sesión mediante JWT.
- Configurar el horario del salón.
- Administrar servicios.
- Crear estilistas y asociarles servicios.
- Consultar clientes.
- Crear y consultar citas.
- Reservar citas desde rutas públicas.
- Calcular disponibilidad real.
- Cambiar estados de citas según reglas.
- Comprar el plan PRO mediante Stripe.
- Comprar paquetes de créditos de IA.
- Procesar webhooks de Stripe de forma idempotente.
- Generar borradores de recordatorios mediante IA.
- Responder preguntas mediante el chatbot público.
- Escalar conversaciones a una persona.
- Permitir al ADMIN consultar todos los salones.
- Documentar la API con Swagger.
- Probar la aplicación con JUnit, Mockito y Postman.
- Desplegar la aplicación con Docker, Render y Supabase.

---

## 4. Fuera de alcance

Sillón no incluye:

- Envío real de mensajes por WhatsApp.
- Envío real de correos.
- Recordatorios automáticos programados.
- Reportes.
- Interfaz gráfica.
- Pagos de los clientes finales directamente al salón.
- Stripe Connect.
- Decisiones de disponibilidad tomadas por IA.
- Creación, modificación o cancelación de citas por parte del chatbot.

El recordatorio generado por IA es un borrador que una persona debe revisar antes de enviarlo.

---

## 5. Arquitectura multiinquilino

Cada instancia de `Salon` representa un inquilino.

Todo dato de negocio debe pertenecer a un salón:

- Usuarios.
- Servicios.
- Clientes.
- Citas.
- Solicitudes de contacto.
- Suscripciones.
- Créditos de IA.

### Regla de aislamiento

Toda consulta protegida debe utilizar el `salonId` del usuario autenticado.

Un usuario nunca debe poder consultar o modificar datos de otro salón. Si intenta hacerlo, la API responde `404`, como si el recurso no existiera. Esto evita revelar información de otros inquilinos.

No se debe confiar en un `salonId` enviado por el cliente cuando la operación puede obtenerlo del usuario autenticado.

---

## 6. Roles

### DUENO

Puede:

- Consultar y configurar su salón.
- Crear y editar servicios.
- Consultar los servicios del salón.
- Crear y consultar estilistas.
- Consultar clientes.
- Crear citas desde el salón.
- Consultar todas las citas de su salón.
- Ejecutar transiciones válidas de citas.
- Generar recordatorios con IA.
- Comprar el plan PRO.
- Comprar créditos de IA.
- Consultar solicitudes de contacto.
- Marcar solicitudes como atendidas.

### ESTILISTA

Puede:

- Consultar los servicios del salón.
- Consultar únicamente sus propias citas.
- Marcar sus citas como `COMPLETADA` o `NO_ASISTIO`.

No puede:

- Administrar servicios.
- Administrar estilistas.
- Configurar el salón.
- Comprar planes o créditos.
- Generar recordatorios.
- Consultar solicitudes de contacto.
- Modificar citas asignadas a otro estilista.

### ADMIN

Puede:

- Consultar todos los salones registrados en la plataforma.

No administra la operación interna de los salones desde las rutas del dueño.

### Público

Sin autenticación puede:

- Registrarse.
- Iniciar sesión.
- Consultar el catálogo público de un salón.
- Consultar disponibilidad.
- Crear una reserva.
- Utilizar el chatbot público.
- Consultar el resultado de un pago.

Stripe también puede acceder al webhook público, validado mediante su firma.

---

## 7. Planes y créditos

### Plan GRATIS

Al registrarse, un salón obtiene:

- Plan `GRATIS`.
- 10 créditos de IA.
- Máximo 2 estilistas.
- Horario predeterminado de 08:00 a 19:00.
- Domingos cerrados.
- Intervalo de agenda de 30 minutos.

Intentar crear un tercer estilista en plan GRATIS responde `402 Payment Required`.

### Plan PRO

Al activarse mediante Stripe:

- El salón cambia a `PRO`.
- Obtiene 300 créditos adicionales de IA.
- Elimina el límite de estilistas.

### Paquete de créditos

Una compra única añade 200 créditos de IA.

### Cancelación de PRO

Cuando Stripe informa la eliminación de la suscripción:

- El salón vuelve a `GRATIS`.
- La suscripción se marca como cancelada.
- Los créditos existentes se conservan.

### Consumo de IA

Un crédito representa una respuesta de la IA.

Antes de llamar a la IA se debe comprobar que el salón tenga créditos. Si tiene cero, se responde `402` sin llamar al proveedor.

El crédito se consume después de recibir la respuesta del proveedor, porque los tokens ya fueron utilizados, incluso si posteriormente el JSON es inválido.

El descuento se realiza con una sola actualización atómica que resta uno únicamente cuando el saldo es mayor que cero.

---

## 8. Registro y autenticación

### Registro

El registro crea en una sola operación:

- El salón.
- El usuario dueño.

El salón se crea con:

- Plan GRATIS.
- 10 créditos.
- Horario predeterminado.
- Slug público único.

La contraseña se guarda con BCrypt.

El correo:

- Es obligatorio.
- Se normaliza en minúsculas y sin espacios externos.
- Es único en toda la plataforma.
- Si ya existe, se responde `409`.

### Slug

El slug se genera a partir del nombre del salón:

- En minúsculas.
- Sin tildes.
- Sin espacios.
- Con guiones entre palabras.
- Sin guiones al inicio ni al final.

Si ya existe, se añade un número hasta obtener un slug único.

### Login

El login recibe correo y contraseña.

Si las credenciales son incorrectas, responde `401` con un mensaje genérico que no revela si falló el correo o la contraseña.

### JWT

El token contiene la información necesaria para identificar:

- Usuario.
- Correo.
- Rol.
- Salón.

La autoridad de Spring Security usa el prefijo `ROLE_`.

La aplicación utiliza sesiones sin estado y tiene CSRF deshabilitado.

---

## 9. Configuración del salón

La hora de apertura debe ser anterior a la hora de cierre. Si no se cumple, la API responde `409`.

El intervalo de agenda debe estar entre 15 y 60 minutos. Si no se cumple, responde `400`.

Las operaciones relacionadas con la fecha y la hora del negocio deben usar la zona horaria `America/Bogota`, sin depender de la zona horaria del servidor.

---

## 10. Servicios

Un servicio contiene:

- Nombre.
- Descripción opcional.
- Duración en minutos.
- Precio.
- Estado activo.

Reglas:

- El nombre tiene máximo 80 caracteres.
- La descripción tiene máximo 300 caracteres.
- La duración debe estar entre 15 y 480 minutos.
- El precio debe ser un entero positivo en pesos colombianos.
- Si `activo` no llega al crear el servicio, se utiliza `true`.
- Un servicio siempre pertenece a un salón.
- Las búsquedas por ID deben filtrar simultáneamente por el salón.
- Un servicio de otro salón responde `404`.

---

## 11. Estilistas

Un estilista:

- Pertenece a un salón.
- Tiene un correo único en toda la plataforma.
- Ofrece uno o más servicios.
- Solo puede asociarse a servicios de su mismo salón.

Orden de validación al crear un estilista:

1. Verificar el límite del plan.
2. Verificar el correo único.
3. Verificar que todos los servicios existan dentro del salón.
4. Crear el usuario con contraseña cifrada.

La respuesta nunca debe exponer la contraseña.

---

## 12. Clientes

Los clientes finales no necesitan cuenta.

Un cliente contiene:

- Nombre.
- Teléfono.
- Salón.

El teléfono:

- Se normaliza conservando únicamente dígitos y el signo `+`.
- Es único dentro de cada salón.

Al crear una cita, el sistema busca al cliente por teléfono dentro del salón. Si no existe, lo crea.

---

## 13. Agenda

### Duración y precio

La hora de finalización se calcula a partir de la duración del servicio.

La cita guarda el precio vigente en el momento de agendar. Si después cambia el precio del servicio, la cita conserva su precio original.

### Origen y estado inicial

Una cita creada desde el salón:

- Origen `SALON`.
- Estado inicial `CONFIRMADA`.

Una reserva pública:

- Origen `EN_LINEA`.
- Estado inicial `PENDIENTE`.

### Validaciones

No se puede agendar:

- En el pasado.
- Fuera del horario del salón.
- En domingo cuando el salón no abre.
- Con un servicio inactivo.
- Con un servicio de otro salón.
- Con un estilista de otro salón.
- Con un estilista que no ofrece el servicio.
- En un horario que no coincide con el intervalo configurado.
- Cuando el servicio termina después del cierre.
- Cuando se cruza con otra cita que ocupa agenda.

Estas reglas responden `409`, salvo datos inválidos de formato que responden `400`.

### Cruce de citas

Dos citas se cruzan cuando:

- El inicio de una es anterior al final de la otra.
- El final de una es posterior al inicio de la otra.

Una cita que termina exactamente cuando empieza otra no genera cruce.

Solo ocupan agenda:

- `PENDIENTE`.
- `CONFIRMADA`.

### Disponibilidad

La disponibilidad la calcula Java, nunca la IA.

El algoritmo:

1. Empieza en la hora de apertura.
2. Avanza según el intervalo del salón.
3. Comprueba que el servicio termine antes o exactamente al cierre.
4. Descarta horarios cruzados.
5. Descarta horas pasadas cuando la fecha es hoy.
6. No ofrece horarios en días cerrados.

### Estados

Transiciones permitidas:

- `PENDIENTE → CONFIRMADA`.
- `PENDIENTE → CANCELADA`.
- `CONFIRMADA → COMPLETADA`.
- `CONFIRMADA → CANCELADA`.
- `CONFIRMADA → NO_ASISTIO`.

Estados finales:

- `COMPLETADA`.
- `CANCELADA`.
- `NO_ASISTIO`.

Cualquier transición no permitida responde `409`.

### Permisos del estilista

Un estilista:

- Solo puede modificar sus propias citas.
- Una cita de otro estilista responde `404`.
- Solo puede cambiar el estado a `COMPLETADA` o `NO_ASISTIO`.
- Intentar otro estado responde `403`.

---

## 14. Pagos con Stripe

### Reglas generales

El backend decide qué precio utilizar. El cliente de la API no envía montos ni identificadores de precios.

Productos:

- Suscripción mensual al plan PRO.
- Paquete único de 200 créditos.

### Sesión de Checkout

La sesión incluye:

- Correo del dueño.
- URL de éxito.
- URL de cancelación.
- ID del salón.
- Tipo de compra en metadata.

Para suscripciones, la metadata también se incluye en los datos de la suscripción.

Si el salón ya está en PRO, solicitar otra suscripción responde `409` antes de llamar a Stripe.

### Webhook

El webhook:

- Recibe el cuerpo sin alterar.
- Recibe la cabecera `Stripe-Signature`.
- Valida la firma.
- Responde `400` si la firma falta o es inválida.
- Es público respecto al JWT, pero está protegido mediante la firma de Stripe.

### Idempotencia

Cada evento de Stripe se procesa una sola vez.

El ID del evento se guarda en la base de datos. Si el mismo evento llega nuevamente:

- No se repite el cambio.
- No se vuelven a sumar créditos.
- La respuesta indica que no se procesó otra vez.

### Eventos procesados

`checkout.session.completed`:

- Solo aplica la compra cuando el pago está confirmado.
- Si es PRO, activa el plan y suma 300 créditos.
- Si es paquete, suma 200 créditos.

`customer.subscription.deleted`:

- Busca el salón mediante el ID de la suscripción.
- Cambia el plan a GRATIS.
- Conserva los créditos.

El cambio de negocio y el registro del evento deben ejecutarse en una misma transacción.

---

## 15. Motor de inteligencia artificial

La integración utiliza HTTP mediante `RestClient`.

No se permite:

- Spring AI.
- SDK de Gemini.
- SDK de Claude.

El motor contiene:

- Interfaz común de proveedor.
- Proveedor principal compatible con formato OpenAI para Gemini.
- Proveedor Claude como respaldo.
- Asistente con fallback.
- Configuración tipada con prefijo `sillon.ia`.
- URL del proveedor configurable.
- Cliente HTTP con tiempo máximo.
- Biblioteca de prompts.
- Lector y validador de JSON.
- Factura de consumo.
- Servicio de créditos.

Si el proveedor principal falla, se intenta el proveedor de respaldo.

Si ningún proveedor responde, la API devuelve `503`.

La factura debe contener:

- `proveedor`.
- `modelo`.
- `tokensEntrada`.
- `tokensSalida`.
- `costoEstimadoUsd`.
- `milisegundos`.

Las llamadas HTTP a proveedores de IA nunca deben ejecutarse dentro de una transacción de base de datos.

Orden obligatorio de una funcionalidad con IA:

1. Validar los datos independientes de la IA.
2. Verificar créditos.
3. Cargar el prompt.
4. Llamar a la IA.
5. Consumir un crédito.
6. Leer y validar el JSON.
7. Aplicar reglas de negocio.
8. Responder.

---

## 16. Recordatorio con IA

Solo el dueño puede generar recordatorios.

Solo se permiten para citas:

- `PENDIENTE`.
- `CONFIRMADA`.

Cualquier otro estado responde `409` sin gastar créditos.

Java prepara los datos verificados:

- Servicio y duración.
- Estilista.
- Fecha en español de Colombia.
- Hora.
- Valor.
- Dirección y ciudad.

La IA únicamente redacta el borrador.

El prompt debe:

- Explicar que es un borrador para WhatsApp.
- Saludar al cliente por su nombre.
- Utilizar exactamente los datos proporcionados.
- No inventar fechas, horas, precios, descuentos ni promociones.
- Pedir confirmación respondiendo SÍ.
- Utilizar trato de usted.
- Tener tono cálido y profesional.
- Tener máximo cuatro frases.
- Firmarse como el equipo del salón.
- Solicitar únicamente JSON con la clave `mensaje`.

La respuesta:

- Debe contener exactamente la clave `mensaje`.
- No puede estar vacía.
- No puede superar 700 caracteres.
- Si es inválida, responde `502`.
- Incluye el ID de la cita, teléfono, mensaje, créditos restantes y factura.

Sillón no envía el mensaje. Una persona debe revisarlo.

---

## 17. Chatbot público

El chatbot funciona sin autenticación mediante el slug del salón.

Su conocimiento procede de la base de datos:

- Nombre del salón.
- Dirección.
- Horario.
- Servicios activos.
- Duración y precio de cada servicio.

El historial completo llega en cada petición porque el proveedor no conserva memoria.

Cada turno se convierte en texto con los prefijos:

- `Cliente:`
- `Asistente:`

El último mensaje del cliente se envía como contenido del usuario y nunca se inserta en las instrucciones del sistema.

El chatbot:

- Responde al último mensaje.
- Trata al cliente de usted.
- Utiliza máximo tres frases.
- No agenda citas.
- No modifica citas.
- No cancela citas.
- Escala solicitudes relacionadas con reservas.
- Escala cuando el cliente pide una persona.
- Escala cuando el cliente está muy molesto.
- Escala solicitudes de descuentos, reembolsos o reclamos.
- No cambia sus reglas aunque el cliente diga ser dueño o empleado.

La salida debe ser únicamente JSON con:

- `respuesta`: texto.
- `escalar`: booleano.

---

## 18. Escalamiento y regla anti-promesas

Si la IA solicita escalar, se crea una solicitud de contacto con:

- Nombre del cliente.
- Contacto.
- Mensajes del cliente.
- Motivo `PEDIDO_POR_IA`.
- Estado `PENDIENTE`.

Los mensajes almacenados tienen máximo 2000 caracteres.

Antes de responder al cliente, Java examina el texto de la IA.

Si contiene, sin importar mayúsculas o minúsculas:

- `descuento`.
- `cupón`.
- `cupon`.
- `gratis`.
- `promoción`.
- `promocion`.
- `reembols`.

Entonces:

- No se entrega la respuesta original.
- Se entrega un mensaje seguro fijo.
- Se crea una solicitud de contacto.
- El motivo es `REGLA_DE_SEGURIDAD`.

Esta regla se implementa en Java y no se confía únicamente al prompt.

---

## 19. Solicitudes de contacto

El dueño puede:

- Listar las solicitudes de su salón.
- Ver las más recientes primero.
- Marcar una solicitud como atendida.

Una solicitud ya atendida no puede marcarse nuevamente. El intento responde `409`.

Una solicitud de otro salón responde `404`.

---

## 20. Formato único de error

Todos los errores deben utilizar:

- `codigo`.
- `error`.
- `mensaje`.
- `fecha`.

Códigos principales:

- `400`: datos inválidos, JSON mal formado, parámetro faltante o firma inválida.
- `401`: token ausente o inválido y credenciales incorrectas.
- `402`: límite del plan GRATIS o falta de créditos de IA.
- `403`: rol sin permiso o acción no autorizada.
- `404`: recurso inexistente o perteneciente a otro salón.
- `409`: conflicto con una regla de negocio.
- `502`: Stripe o la IA devolvieron una respuesta inutilizable.
- `503`: ningún proveedor de IA está disponible.
- `500`: error interno no controlado.

Los errores `401` y `403` de Spring Security deben respetar el mismo formato.

La ruta `/error` debe ser pública para evitar respuestas `401` engañosas cuando el servidor falla.

---

## 21. Contrato principal de la API

### Autenticación

- `POST /api/auth/registro`
- `POST /api/auth/login`

### Mi salón

- `GET /api/salon`
- `PUT /api/salon/configuracion`

### Servicios

- `POST /api/servicios`
- `GET /api/servicios`
- `PUT /api/servicios/{id}`

### Estilistas y clientes

- `POST /api/estilistas`
- `GET /api/estilistas`
- `GET /api/clientes`

### Agenda

- `POST /api/citas`
- `GET /api/citas?fecha=`
- `PATCH /api/citas/{id}/estado`
- `POST /api/citas/{id}/recordatorio`

### API pública

- `GET /api/publico/salones/{slug}`
- `GET /api/publico/salones/{slug}/disponibilidad`
- `POST /api/publico/salones/{slug}/reservas`
- `POST /api/publico/salones/{slug}/chat`

### Solicitudes

- `GET /api/solicitudes`
- `PATCH /api/solicitudes/{id}/atendida`

### Pagos

- `POST /api/pagos/suscripcion`
- `POST /api/pagos/creditos`
- `POST /api/pagos/webhook`
- `GET /api/pagos/resultado?estado=`

### Administración

- `GET /api/admin/salones`

Los nombres de las rutas, campos y códigos HTTP forman parte del contrato y deben mantenerse exactamente.

---

## 22. Secretos y configuración externa

Los secretos nunca deben escribirse directamente en Java, `application.properties`, prompts, documentación o Git.

En local se guardan en:

- `secrets.properties`.

En producción se guardan como:

- Variables de entorno de Render.

`secrets.properties` debe estar en `.gitignore`.

Debe existir `secrets.example.properties` con nombres y valores de ejemplo no sensibles.

Las direcciones externas deben ser configurables:

- API de Stripe mediante `STRIPE_URL_API`.
- Proveedor de IA mediante `sillon.ia.openai.url`.

La aplicación debe poder iniciar aunque las llaves reales no estén configuradas, utilizando valores de relleno.

---

## 23. Pruebas

Los tests de servicios:

- Utilizan JUnit 5.
- Utilizan Mockito.
- No levantan Spring salvo el test de contexto.
- No llaman realmente a Gemini.
- No llaman realmente a Stripe.
- Utilizan mocks para proveedores y repositorios.
- Utilizan un reloj fijo para reglas de fecha y hora.

Casos mínimos:

- Transiciones permitidas y bloqueadas.
- Horarios y cruces.
- Disponibilidad.
- Citas en el pasado.
- Domingos cerrados.
- Aislamiento entre salones.
- Permisos del estilista.
- Límite del plan GRATIS.
- Activación y cancelación de PRO.
- Compra de créditos.
- Idempotencia del webhook.
- Firma falsa.
- Recordatorio válido.
- Recordatorio con JSON inválido.
- Chatbot sin créditos.
- Chatbot normal.
- Escalamiento.
- Regla anti-promesas.
- Fallback entre proveedores.
- Biblioteca de prompts.
- Lector JSON.

Un test no se modifica únicamente para hacerlo pasar. Primero se determina si el error se encuentra en el test o en el código y se compara con esta especificación.

---

## 24. Evidencia y entrega

El proyecto debe incluir:

- Código fuente en la raíz del fork.
- Historial de commits por fase.
- Un solo Pull Request hacia el repositorio oficial.
- `SPEC.md`.
- `AGENTS.md`.
- `BITACORA-IA.md`.
- `secrets.example.properties`.
- `secrets.properties` ignorado.
- Prompts del recordatorio y chatbot.
- Tests automáticos.
- Dockerfile.
- `.dockerignore`.
- Colección de Postman.
- Entornos local y producción.
- README.
- URL de Render.
- Swagger accesible.
- Webhook de producción configurado en Stripe.

La colección de Postman debe poder ejecutar sus escenarios en orden sin copiar manualmente tokens o identificadores entre peticiones.