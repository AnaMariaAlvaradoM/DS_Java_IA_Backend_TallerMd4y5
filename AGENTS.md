# AGENTS.md · Reglas para trabajar en Sillón

## 1. Propósito

Este archivo define las reglas que debe seguir cualquier agente de IA o asistente de programación al analizar, modificar, probar o documentar el proyecto Sillón.

La fuente de verdad funcional es `SPEC.md`, construida a partir de la guía oficial del proyecto. Ningún agente puede cambiar reglas de negocio, permisos, contratos HTTP, nombres de campos o alcance sin aprobación explícita.

---

## 2. Contexto del proyecto

Sillón es una API REST SaaS multiinquilino para barberías y salones de belleza.

Tecnologías principales:

- Java.
- Spring Boot.
- Maven.
- Spring Data JPA.
- Spring Security.
- JWT.
- BCrypt.
- MySQL en local.
- PostgreSQL con Supabase en producción.
- Stripe en modo prueba.
- Gemini por HTTP mediante `RestClient`.
- Claude como proveedor de respaldo.
- JUnit 5.
- Mockito.
- Swagger/OpenAPI.
- Docker.
- Render.

No hay interfaz gráfica. La API se consume mediante Postman, Swagger o un cliente externo.

---

## 3. Organización por dominios

El código debe mantenerse organizado por dominio funcional.

Paquetes principales:

- `common`: errores, respuestas compartidas y configuración común.
- `security`: JWT, filtros y reglas de acceso.
- `auth`: registro y autenticación.
- `salon`: salón, plan, horario y créditos.
- `usuarios`: dueños, estilistas y roles.
- `servicios`: catálogo de servicios.
- `clientes`: clientes finales.
- `citas`: agenda, estados, disponibilidad y recordatorios.
- `publico`: catálogo, disponibilidad, reservas y chatbot público.
- `pagos`: Stripe, Checkout, suscripciones, créditos y webhooks.
- `chat`: chatbot y solicitudes de contacto.
- `ia`: proveedores, fallback, prompts, JSON, facturas y créditos.

No crear paquetes genéricos que mezclen responsabilidades de distintos dominios.

---

## 4. Aislamiento multiinquilino

Esta es una regla crítica.

Todo dato de negocio pertenece a un salón.

Las consultas protegidas deben filtrar con el `salonId` del usuario autenticado.

Reglas obligatorias:

1. No confiar en un `salonId` enviado por el cliente cuando puede obtenerse del usuario autenticado.
2. Buscar recursos mediante `id` y `salonId` en la misma consulta.
3. No cargar primero por `id` para después comprobar el salón.
4. Si el recurso existe, pero pertenece a otro salón, responder `404`.
5. No revelar que un recurso de otro salón existe.
6. No devolver información de otros salones en listados.
7. No permitir relaciones entre entidades de salones distintos.
8. Todo nuevo repositorio debe revisarse para comprobar que no rompe el aislamiento.

Ejemplo correcto:

```text
repository.findByIdAndSalonId(id, actor.salonId())
```

Ejemplo incorrecto:

```text
repository.findById(id)
```

seguido de una comprobación manual del salón.

---

## 5. Usuario autenticado

Los controladores protegidos reciben al usuario autenticado mediante `@AuthenticationPrincipal`.

El principal debe permitir identificar:

- ID del usuario.
- Correo.
- Rol.
- ID del salón.

Los servicios reciben únicamente la información necesaria para aplicar las reglas de negocio.

No obtener el salón desde un parámetro de la URL o del cuerpo cuando el usuario autenticado ya determina el salón.

---

## 6. Roles y permisos

No ampliar permisos sin consultar `SPEC.md`.

Reglas generales:

- `DUENO` administra su salón.
- `ESTILISTA` consulta sus citas y solo cambia las suyas a `COMPLETADA` o `NO_ASISTIO`.
- `ADMIN` consulta todos los salones desde las rutas administrativas.
- Los clientes finales utilizan rutas públicas sin crear una cuenta.
- Solo `DUENO` compra planes, compra créditos, genera recordatorios y consulta solicitudes.
- Stripe accede al webhook sin JWT, pero debe superar la verificación de firma.

Las reglas de `SecurityConfig` deben coincidir con las validaciones de los servicios. No depender únicamente de la seguridad del controlador.

---

## 7. Contrato HTTP

El contrato de `SPEC.md` debe respetarse literalmente.

No cambiar sin autorización:

- Rutas.
- Métodos HTTP.
- Nombres de campos.
- Códigos de respuesta.
- Estructura de DTO.
- Valores de enumeraciones.
- Formato de fechas y horas.

Una solución técnicamente equivalente que cambie el contrato puede fallar en el calificador automático.

Los errores deben contener:

- `codigo`.
- `error`.
- `mensaje`.
- `fecha`.

Códigos principales:

- `400`: datos inválidos.
- `401`: autenticación inválida o ausente.
- `402`: pago requerido o falta de créditos.
- `403`: acción no autorizada.
- `404`: recurso inexistente o perteneciente a otro salón.
- `409`: conflicto con una regla de negocio.
- `502`: respuesta externa inutilizable.
- `503`: proveedores externos no disponibles.

---

## 8. Entidades y DTO

### Entidades

Las entidades JPA:

- Utilizan clases normales.
- Tienen constructor vacío cuando JPA lo requiere.
- Usan getters y setters explícitos.
- No utilizan Lombok.
- Guardan enumeraciones mediante `EnumType.STRING`.
- No se devuelven directamente si exponen datos internos o relaciones innecesarias.

### DTO

Los DTO inmutables pueden implementarse mediante `record`.

Los DTO deben incluir únicamente los campos definidos por el contrato.

No exponer:

- Contraseñas.
- Llaves.
- Correos en el catálogo público.
- Datos internos de Stripe.
- Relaciones completas no solicitadas.
- Información de otros salones.

---

## 9. Fechas y horas

Las reglas de fecha y hora deben utilizar un `Clock` configurado con la zona del negocio.

Zona horaria:

```text
America/Bogota
```

No utilizar directamente:

```text
LocalDate.now()
LocalTime.now()
LocalDateTime.now()
```

En nuevas reglas de negocio dependientes del tiempo.

Preferir:

```text
LocalDate.now(clock)
LocalTime.now(clock)
LocalDateTime.now(clock)
```

Esto permite:

- Comportamiento correcto en Render.
- Tests reproducibles.
- Uso de un reloj fijo durante pruebas.

Las horas en español deben normalizar espacios especiales cuando se espera texto como:

```text
10:30 a. m.
```

---

## 10. Agenda

La disponibilidad y las reglas de agenda siempre se calculan en Java.

La IA nunca decide:

- Si una fecha es válida.
- Si un horario está libre.
- Si un servicio cabe antes del cierre.
- Si existe un cruce.
- Si un estilista ofrece un servicio.
- Si una transición de estado es válida.

Solo ocupan agenda:

- `PENDIENTE`.
- `CONFIRMADA`.

Dos citas se cruzan cuando:

```text
inicioA < finB y finA > inicioB
```

Una cita que termina exactamente cuando empieza otra no genera cruce.

Las transiciones permitidas se mantienen en el modelo de estados. No escribir condiciones contradictorias en distintos servicios.

---

## 11. Pagos con Stripe

Las reglas de pagos se deciden en el backend.

El cliente no puede enviar:

- Precio.
- Monto.
- Identificador de precio de Stripe.
- Créditos que desea añadir.

El backend elige el precio según el tipo de compra.

El webhook:

- Debe recibir el cuerpo como texto sin modificar.
- Debe verificar `Stripe-Signature`.
- Debe ser idempotente.
- Debe registrar el ID del evento.
- No debe aplicar dos veces el mismo evento.
- Debe guardar el evento y el cambio de negocio en una sola transacción.

No escribir llaves de Stripe dentro del código ni de `application.properties`.

La URL base de Stripe debe ser configurable para que el calificador pueda utilizar un simulador.

---

## 12. Inteligencia artificial

Las llamadas a IA se hacen por HTTP con `RestClient`.

No utilizar:

- Spring AI.
- SDK de Gemini.
- SDK de Claude.
- Dependencias adicionales de IA.

Estructura obligatoria:

- Contrato común de proveedor.
- Proveedor principal compatible con formato OpenAI.
- Proveedor Claude como respaldo.
- Fallback.
- Configuración tipada.
- URL configurable.
- Timeout.
- Biblioteca de prompts.
- Lector JSON.
- Factura.
- Servicio de créditos.

Si el proveedor principal falla, se intenta el respaldo.

Si ambos fallan, responder `503`.

No introducir la clave real en:

- Código.
- Prompts.
- Tests.
- Documentación.
- Git.
- Mensajes de depuración.

---

## 13. Java calcula y la IA redacta

Esta regla no se negocia.

Java debe:

- Consultar la base de datos.
- Aplicar permisos.
- Filtrar por salón.
- Calcular fechas.
- Calcular horas.
- Calcular precios.
- Calcular disponibilidad.
- Aplicar estados.
- Preparar datos verificados.
- Detectar promesas prohibidas.
- Crear solicitudes de contacto.
- Consumir créditos.

La IA únicamente:

- Redacta el recordatorio.
- Redacta la respuesta del chatbot.
- Devuelve JSON con las claves pedidas.

No pedir a la IA que invente, calcule o confirme datos de negocio.

---

## 14. Orden de una funcionalidad con IA

El orden obligatorio es:

1. Validar datos que no dependen de la IA.
2. Verificar créditos.
3. Cargar el prompt.
4. Llamar a la IA.
5. Consumir un crédito.
6. Leer y validar el JSON.
7. Aplicar reglas de negocio.
8. Responder.

No consumir créditos antes de llamar a la IA.

No omitir el consumo cuando la IA respondió, aunque el JSON sea inválido.

El descuento debe ser atómico y nunca permitir créditos negativos.

---

## 15. Transacciones e IA

Nunca ejecutar una llamada HTTP a IA dentro de una transacción de base de datos.

Una petición externa puede tardar y no debe mantener una conexión ocupada.

Separar:

- Lectura y validación de datos.
- Llamada HTTP.
- Consumo transaccional del crédito.
- Persistencia posterior.

No añadir `@Transactional` a un método que contenga directamente la llamada al proveedor de IA.

---

## 16. Prompts

Los prompts se guardan en:

```text
src/main/resources/prompts
```

No escribir prompts completos directamente en las clases Java.

Archivos del producto:

- `recordatorio.txt`.
- `chatbot.txt`.

Los marcadores pendientes deben detectarse antes de llamar al proveedor.

Claves exactas:

### Recordatorio

```json
{"mensaje":"..."}
```

### Chatbot

```json
{
  "respuesta":"...",
  "escalar":false
}
```

No cambiar esas claves.

El texto del cliente del chatbot nunca se inserta en las instrucciones. Se envía como mensaje separado.

---

## 17. Lectura y validación de JSON

Toda respuesta de IA debe validarse.

Comprobar:

- Que exista contenido.
- Que sea JSON válido.
- Que sea un objeto.
- Que incluya las claves exactas.
- Que los tipos sean correctos.
- Que los textos obligatorios no estén vacíos.
- Que no existan claves inesperadas cuando el contrato exige claves exactas.

Una respuesta inutilizable produce `502`.

No aceptar silenciosamente texto libre cuando se pidió JSON.

---

## 18. Regla anti-promesas

La regla anti-promesas se implementa en Java.

No confiar únicamente en el prompt.

Si la respuesta contiene alguno de estos términos, sin importar mayúsculas:

- `descuento`.
- `cupón`.
- `cupon`.
- `gratis`.
- `promoción`.
- `promocion`.
- `reembols`.

Entonces:

- Sustituir la respuesta de IA por el mensaje seguro.
- Escalar.
- Crear solicitud con motivo `REGLA_DE_SEGURIDAD`.

No devolver al cliente la promesa producida por el modelo.

---

## 19. Dependencias

No agregar dependencias sin autorización.

Antes de proponer una dependencia:

1. Comprobar si Spring Boot o Java ya resuelven la necesidad.
2. Explicar por qué la dependencia actual no permite resolverla.
3. Evaluar impacto en Maven, Docker y despliegue.
4. Obtener aprobación.

No introducir Lombok, Spring AI ni SDK de proveedor.

---

## 20. Tests

No modificar un test únicamente para hacerlo pasar.

Cuando un test falla:

1. Leer el primer error relevante.
2. Identificar la regla de negocio probada.
3. Comparar el test con `SPEC.md`.
4. Determinar si el error está en el test o en el código.
5. Corregir el elemento equivocado.
6. Ejecutar nuevamente.

Los tests:

- No llaman Gemini.
- No llaman Claude.
- No llaman Stripe real.
- Utilizan mocks.
- Utilizan reloj fijo.
- Verifican que no se guarde cuando una operación falla.
- Verifican permisos y aislamiento.
- Verifican códigos y contratos.

No borrar tests existentes sin una razón explicada.

---

## 21. Flujo de trabajo

Antes de modificar código:

1. Leer `SPEC.md`.
2. Identificar la fase.
3. Revisar las clases actuales.
4. Distinguir hechos de hipótesis.
5. Proponer un plan pequeño.
6. Modificar solo lo necesario.
7. Compilar.
8. Ejecutar la aplicación.
9. Probar en Postman o con tests.
10. Revisar el diff.
11. Confirmar que no hay secretos.
12. Crear un commit.

No saltar a otra clase o fase antes de comprobar el paso actual.

Cuando se solicite una clase completa, devolver la clase completa integrada con los cambios, no fragmentos aislados.

No asumir que un paso funcionó hasta que exista evidencia.

---

## 22. Secretos

Nunca mostrar, registrar ni subir:

- Claves de Stripe.
- Secretos de webhook.
- IDs privados de precios cuando se consideren sensibles.
- Llave de Gemini.
- Llave de Claude.
- Secreto JWT.
- Contraseñas de base de datos.

Los secretos locales viven en:

```text
secrets.properties
```

Ese archivo debe estar en `.gitignore`.

Debe existir:

```text
secrets.example.properties
```

con valores ficticios.

Antes de cada commit:

```bash
git status
git diff --cached
git grep "sk_test_"
```

Si aparece una llave real, detener el commit.

Si una llave se filtra, debe revocarse y reemplazarse. Eliminarla en un commit posterior no basta.

---

## 23. Logs y depuración

No dejar en el código final:

- `System.out.println` temporales.
- Tokens.
- Respuestas completas con datos sensibles.
- Llaves.
- Contraseñas.
- Datos de tarjetas.
- Trazas innecesarias.

Utilizar `Logger`.

Para errores externos:

- Registrar el proveedor.
- Registrar la clasificación general del fallo.
- No registrar la llave.
- No registrar credenciales.

Al depurar, analizar primero la primera excepción útil y su causa.

---

## 24. Git y evidencia

Crear commits pequeños por fase o paso terminado.

Antes de hacer push:

1. Confirmar que la aplicación arranca.
2. Confirmar que las pruebas relevantes pasan.
3. Revisar `git status`.
4. Confirmar que no se incluyen secretos.
5. Usar un mensaje descriptivo.
6. Hacer push a la rama del proyecto.

No modificar `.github`.

Mantener un único Pull Request hacia el repositorio oficial.

Registrar los usos importantes de IA en `BITACORA-IA.md`.

---

## 25. Criterio final

Una modificación solo se considera terminada si:

- Respeta `SPEC.md`.
- Mantiene el aislamiento por salón.
- Respeta roles y contrato HTTP.
- No añade secretos.
- No rompe funcionalidades comprobadas.
- Compila.
- Tiene prueba manual o automática.
- Está documentada cuando corresponde.
- Puede ejecutarse fuera del computador del desarrollador.