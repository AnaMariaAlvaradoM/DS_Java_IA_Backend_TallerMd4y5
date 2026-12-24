# Sillón · instrucciones para el agente

## Contexto
Backend SaaS multi-inquilino de agenda inteligente para barberías y salones de belleza.
Antes de cambiar reglas de negocio, lee `SPEC.md`: es la fuente de verdad.

## Stack
- Java 17, Spring Boot 4.1, Maven, MySQL en local y PostgreSQL (Supabase) en producción.
- Configuración solo en `application.properties`. Nunca `application.yml` ni perfiles.
- Jackson 3: el `ObjectMapper` está en `tools.jackson.databind`. Solo las anotaciones como `@JsonProperty` siguen en `com.fasterxml.jackson.annotation`.

## Arquitectura
- Paquete base `com.devsenior.sillon`, organizado por dominio: `compartido/`, `seguridad/`, `auth/`, `salon/`, `usuario/`, `servicio/`, `cliente/`, `cita/`, `publico/`, `pago/`, `chat/`, `ia/`.
- Capas: Controller → Service → Repository. El Controller no tiene lógica de negocio.
- DTOs como `record` en `<dominio>/dto`. Nunca expongas entidades JPA en la API.
- Un mapper propio por dominio (`@Component`), sin librerías de mapeo.
- Inyección por constructor. Nunca `@Autowired` sobre atributos.
- Enums persistidos con `@Enumerated(EnumType.STRING)` y con valores sin tildes (`DUENO`, no `DUEÑO`).
- Errores con excepciones propias y un `@RestControllerAdvice` en `compartido/`. Todo error, incluidos 401 y 403, usa el formato único de cuatro campos: `codigo`, `error`, `mensaje`, `fecha`.
- La conversión de entidad a DTO se hace dentro del método transaccional del servicio, para evitar `could not initialize proxy`.

## Multi-inquilino
- Todo dato pertenece a un salón. Toda consulta filtra por el `salonId` del usuario autenticado.
- El `salonId` sale de `UsuarioPrincipal` (con `@AuthenticationPrincipal`), nunca de la URL ni del cuerpo de la petición.
- Busca siempre por id y salón a la vez. Si el dato es de otro salón, responde 404, nunca 403.

## Fechas y horas
- "Hoy" y "ahora" se calculan con el bean `Clock` de zona `America/Bogota`, recibido por constructor. Nunca uses `LocalDate.now()` ni `LocalDateTime.now()` sin reloj.
- Formatos: fecha `AAAA-MM-DD`, fecha y hora `AAAA-MM-DDTHH:mm:ss`, hora `HH:mm`.
- Al formatear "a. m." en español de Colombia, reemplaza el espacio invisible por un espacio normal.

## Código
- Clases, métodos y variables en español.
- Sin Lombok: getters y setters explícitos.
- Validación de entrada con Jakarta Validation en los DTO de request.
- Los precios son enteros en pesos colombianos.
- Las reglas de agenda viven en una clase propia sin dependencias de base de datos (`ReglasAgenda`). El agendado usa un solo método privado para la cita del salón y la reserva en línea.
- Si devuelves una cita después de cambiarle el estado, guárdala con `saveAndFlush`.

## Seguridad
- JWT con el secreto leído de la configuración y contraseñas con BCrypt. Sesión sin estado y CSRF deshabilitado.
- La autoridad es `ROLE_` más el rol; las reglas usan `hasRole` sin el prefijo.
- Rutas públicas: `/api/auth/**`, `/api/publico/**`, el webhook, `/api/pagos/resultado`, Swagger y `/error`.
- Nunca devuelvas contraseñas ni correos en rutas públicas.

## Tests
- JUnit 5 + Mockito. Los tests del Service no levantan Spring y usan un reloj fijo.
- Ningún test llama a Gemini ni a Stripe.
- Nunca modifiques un test para que pase. Si un test falla, explícame si la causa está en el test o en el código y espera mi decisión.
- Un test rojo contra la SPEC es una pregunta de negocio: no la resuelvas tú.
- Si un cambio de contrato pedido en la SPEC obliga a ajustar cómo se construyen los datos de un test, puedes ajustarlo, pero nunca cambies lo que el test comprueba.
- Los casos de prueba salen de las reglas de la SPEC. Yo decido la lista; tú escribes el código.

## IA
- Todo proveedor de IA implementa la interfaz `ProveedorIA` en el paquete `ia/`.
- Las llamadas HTTP se hacen con `RestClient`. Sin SDKs de proveedores ni Spring AI.
- La dirección del proveedor con formato OpenAI se lee de `sillon.ia.openai.url`. Nunca la escribas fija en el código.
- Nunca escribas llaves en el código ni en `application.properties`: van en `secrets.properties`, que no puedes leer. Nunca pegues una llave en un prompt.
- Antes de usar una URL, un header, un parámetro o un nombre de modelo de una API de IA, verifícalo en la documentación oficial actual. Tu conocimiento puede estar desactualizado.
- Nunca registres en logs el mensaje del cliente ni las llaves.
- Los prompts viven en `src/main/resources/prompts/*.txt` y se cargan con `BibliotecaPrompts`. Nunca escribas un prompt dentro de una clase Java ni modifiques un `.txt` sin que te lo pida.
- El texto del cliente va siempre como mensaje, nunca dentro de las instrucciones.
- Toda respuesta JSON de la IA se lee con `LectorJsonIA` y se valida antes de usarla. JSON inválido o incompleto: 502. Ningún proveedor disponible: 503.
- Los cálculos (fechas, horarios libres, precios, créditos) los hace Java, nunca la IA. Java calcula y la IA redacta.
- Una regla de negocio no se deja solo al prompt: la regla anti-promesas del chatbot se aplica en Java.
- Orden de toda funcionalidad con IA: validar lo que no depende de la IA, verificar créditos, llamar a la IA, consumir el crédito, leer y validar el JSON, aplicar reglas y responder.
- Nunca pongas una llamada a la IA dentro de una transacción de base de datos.
- Consumir un crédito es una sola actualización que resta 1 solo si quedan créditos.

## Pagos (Stripe)
- El backend decide el precio. El cliente de la API nunca envía un precio ni un id de precio.
- El `StripeClient` se construye con la dirección base de `STRIPE_URL_API`.
- El webhook lee el cuerpo como texto plano, verifica la firma (400 si falla), guarda el id del evento para no procesarlo dos veces y todo va en una sola transacción.
- Antes de usar una clase, un método o un parámetro de `stripe-java`, verifícalo en la documentación oficial actual.
- Solo modo prueba.

## Límites
- No agregues dependencias al `pom.xml` sin preguntarme.
- No modifiques `application.properties` salvo que te lo pida.
- No modifiques la carpeta `.github`: ahí vive el calificador.
- No leas ni subas `secrets.properties`, archivos `.env` ni llaves.
- No hagas commits: los hago yo, uno por cada paso en verde.
- Si algo de la SPEC es ambiguo, pregunta antes de suponer.
