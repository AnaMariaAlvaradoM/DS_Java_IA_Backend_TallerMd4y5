# AGENTS.md · Reglas para el agente en Sillón

Sillón es una API REST en Java para la agenda de barberías y salones de belleza. Es un SaaS multi-inquilino: cada salón es un inquilino y nunca ve datos de otro.

`SPEC.md` define qué hace el producto. Este archivo define cómo se escribe el código. Si se contradicen, detente y pregunta.

## Stack

- Java 17, Spring Boot 4.1.x, Maven (`mvnw`).
- Spring Data JPA: MySQL en local y PostgreSQL (Supabase) en producción.
- Spring Security con JWT y BCrypt.
- springdoc 3.x, stripe-java y jjwt.
- JUnit 5 y Mockito.
- Prohibido: Lombok, Spring AI y SDK de IA. La IA se llama por HTTP con `RestClient`.
- No agregues ni actualices dependencias sin preguntar.

## Organización

Paquete base: `com.devsenior.sillon`. Se organiza por dominio:

| Paquete | Responsabilidad |
|---|---|
| `compartido` | Formato de error, manejador global, reloj y Swagger |
| `seguridad` | JWT, filtro y reglas de acceso por rol |
| `auth` | Registro del salón con su dueño y login |
| `salon` | Salón, plan, créditos y configuración |
| `usuario` | Usuarios, roles y estilistas |
| `servicio` | Catálogo de servicios |
| `cliente` | Clientes finales |
| `cita` | Citas, estados, agenda, disponibilidad y recordatorio |
| `publico` | Rutas sin inicio de sesión |
| `pago` | Checkout y webhook de Stripe |
| `chat` | Chatbot y solicitudes de contacto |
| `ia` | Proveedores, fallback, prompts y lectura de JSON |

## Código

- Nombres del negocio en español. Enums sin tildes y guardados con `EnumType.STRING`.
- Getters y setters explícitos. DTOs como `record`.
- Inyección por constructor.
- Los controladores no tienen reglas de negocio ni devuelven entidades.
- Convierte de entidad a DTO dentro del método transaccional del servicio.
- Usa el `ObjectMapper` de `tools.jackson` (Jackson 3).
- Configuración solo en `application.properties`: sin `.yml` ni perfiles.

## Aislamiento entre salones

- Toda consulta de datos privados filtra por el salón del usuario autenticado.
- El `salonId` sale de `@AuthenticationPrincipal`, nunca de la URL ni del cuerpo.
- Busca siempre por id y salón a la vez. Si el dato es de otro salón, responde 404.
- Las rutas públicas ubican el salón por su slug y nunca exponen correos ni contraseñas.

## Contrato y errores

- Respeta al pie de la letra las rutas, los campos y los códigos HTTP de `SPEC.md`.
- Todo error, incluidos 401 y 403, responde con `codigo`, `error`, `mensaje` y `fecha`.
- La ruta `/error` es pública.

## Fechas y dinero

- "Hoy" y "ahora" se calculan con el bean `Clock` del proyecto (`America/Bogota`), recibido por constructor. Nunca uses `LocalDateTime.now()` sin ese reloj.
- Los precios son enteros en pesos colombianos.

## Pagos

- El backend decide el precio. El cliente nunca envía un precio ni un id de precio.
- El webhook recibe el cuerpo como texto plano y verifica la firma.
- Cada evento se procesa una sola vez, y el cambio y el evento se guardan en la misma transacción.
- La dirección de Stripe se lee de la configuración.

## Inteligencia artificial

- Java calcula y valida; la IA solo redacta.
- Los prompts viven en `src/main/resources/prompts/`, no en el código.
- El texto del cliente nunca va dentro de las instrucciones.
- Orden: validar, verificar créditos, llamar a la IA, consumir el crédito, validar el JSON y aplicar las reglas.
- Ninguna llamada a la IA va dentro de una transacción de base de datos.
- La regla anti-promesas se aplica en Java, no solo en el prompt.
- La dirección del proveedor se lee de `sillon.ia.openai.url`.

## Tests

- Los tests de servicios usan Mockito y no levantan Spring.
- Ningún test llama a Stripe ni a Gemini.
- Las reglas de fecha se prueban con un reloj fijo.
- Nunca modifiques un test para que pase. Explica si el error está en el test o en el código y espera la decisión.
- Comando en Windows: `.\mvnw.cmd test`. Requiere MySQL encendido y `secrets.properties` configurado.

## Secretos

- No leas, muestres ni modifiques `secrets.properties` ni archivos `.env`.
- Nunca escribas una llave real en código, tests, documentos, logs o prompts.
- Si falta un valor, agrégalo con un texto de ejemplo en `secrets.example.properties`.

## Forma de trabajar

- Presenta un plan y espera aprobación antes de implementar una fase.
- Trabaja solo en la fase pedida, sin adelantar las siguientes.
- No modifiques `.github/`: ahí vive el calificador.
- No hagas commit ni push sin autorización.
- Al terminar, di qué cambiaste, qué probaste y qué falta por verificar.
