# Sillón · instrucciones para el agente

## Contexto
Backend SaaS multi-inquilino para la gestión de citas de barberías y salones de belleza.
Antes de cambiar reglas de negocio, lee `SPEC.md`: es la fuente de verdad.

## Stack
- Java 17, Spring Boot 4.1.x, Maven, Spring Data JPA, MySQL en local y PostgreSQL (Supabase) en producción.
- Spring Security, JWT, BCrypt, Swagger/OpenAPI con springdoc 3.x y Stripe en modo prueba.
- Docker y Render para el despliegue.
- Configuración solo en `application.properties`. Nunca `application.yml` ni perfiles.

## Arquitectura
- Paquete base `com.devsenior.sillon`, organizado por dominio: `compartido/`, `seguridad/`, `auth/`, `salon/`, `usuario/`, `servicio/`, `cliente/`, `cita/`, `publico/`, `pago/`, `chat/`, `ia/`.
- Capas: Controller → Service → Repository. El Controller no tiene lógica de negocio.
- DTOs como `record` en `<dominio>/dto`. Nunca expongas entidades JPA en la API.
- Un mapper propio por dominio (`@Component`), sin librerías de mapeo.
- Inyección por constructor. Nunca `@Autowired` sobre atributos.
- Enums persistidos con `@Enumerated(EnumType.STRING)`.
- Errores con excepciones propias y un `@RestControllerAdvice` en `compartido/`.

## Código
- Clases, métodos y variables en español.
- Sin Lombok: getters y setters explícitos.
- Validación de entrada con Jakarta Validation en los DTO de request.

## Tests
- JUnit 5 + Mockito. Los tests del Service no levantan Spring.
- Nunca modifiques un test para que pase. Si un test falla, explícame si la causa está en el test o en el código y espera mi decisión.
- Un test rojo contra la SPEC es una pregunta de negocio: no la resuelvas tú.
- Si un cambio de contrato pedido en la SPEC obliga a ajustar cómo se construyen los datos de un test, puedes ajustarlo, pero nunca cambies lo que el test comprueba.

## IA
- Todo proveedor de IA implementa la interfaz `ProveedorIA` en el paquete `ia/`.
- Las llamadas HTTP se hacen con `RestClient`. Sin SDKs de proveedores ni Spring AI.
- Nunca escribas llaves en el código ni en `application.properties`: van en `secrets.properties`, que no puedes leer.
- Antes de usar una URL, un header, un parámetro o un nombre de modelo de una API de IA, verifícalo en la documentación oficial actual. Tu conocimiento puede estar desactualizado.
- Nunca registres en logs el mensaje del cliente ni las llaves.
- Los prompts viven en `src/main/resources/prompts/*.txt` y se cargan con `BibliotecaPrompts`. Nunca escribas un prompt dentro de una clase Java ni modifiques un `.txt` sin que te lo pida.
- El texto del cliente va siempre como mensaje, nunca dentro de las instrucciones.
- Toda respuesta JSON de la IA se lee con `LectorJsonIA` y se valida antes de usarla.
- Los cálculos (fechas, duración, disponibilidad, precios y créditos) los hace Java, nunca la IA.
- La IA nunca toma una decisión con efecto real (pagos, reservas, modificaciones, cancelaciones o envíos): solo redacta respuestas y recordatorios, y puede solicitar escalamiento según la SPEC.
- Verifica los créditos antes de llamar a la IA; descuenta atómicamente después de recibir respuesta y antes de validar el JSON. No mantengas una transacción de base de datos durante la llamada externa.
- Usa los datos reales del salón y aplica las reglas de escalamiento y anti-promesas en Java.
- Conserva la URL configurable `sillon.ia.openai.url` para permitir el uso del simulador.
- Respeta las claves JSON del contrato: `mensaje` para recordatorios; `respuesta` y `escalar` para chatbot.

## Seguridad y aislamiento
- Filtra los datos privados por el salón del usuario autenticado. No confíes en un identificador de salón enviado por el cliente.
- En rutas públicas identifica el salón por su slug; respeta los permisos y excepciones del contrato, incluida la administración global.
- Devuelve 404 ante intentos de acceso a datos de otro salón. Aplica los permisos de DUENO, ESTILISTA y ADMIN según la SPEC.
- Guarda las contraseñas con BCrypt y nunca las expongas en respuestas.

## Fechas y agenda
- Inyecta el `Clock` del proyecto con zona `America/Bogota` para todas las reglas dependientes del tiempo actual.
- Calcula en Java la duración, el fin de la cita, la disponibilidad y los cruces según la SPEC.

## Pagos
- Determina los precios en el backend, valida la firma del webhook y procesa los eventos de Stripe de forma idempotente.
- Conserva la URL de Stripe configurable mediante `STRIPE_URL_API`.

## Límites
- No modifiques `.github/` ni el calificador automático.
- Respeta exactamente las rutas, campos JSON, validaciones y códigos HTTP del contrato de la API.
- No leas ni subas secretos, llaves o archivos `.env`.
- Trabaja una fase a la vez: presenta el plan y espera mi aprobación antes de implementar.
- No implementes funcionalidades fuera del alcance de la SPEC.
- No agregues dependencias al `pom.xml` sin preguntarme.
- No modifiques `application.properties` salvo que te lo pida.
- Si algo de la SPEC es ambiguo, pregunta antes de suponer.
