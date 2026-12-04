# Sillón · instrucciones para el agente

## Contexto
Backend SaaS de agenda para barberías y salones de belleza (multi-inquilino: cada salón es un inquilino).
Antes de cambiar reglas de negocio, lee `SPEC.md`: es la fuente de verdad.

## Stack
- Java 17, Spring Boot 4.1, Maven. MySQL en local y PostgreSQL (Supabase) en producción.
- Configuración solo en `application.properties`. Nunca `application.yml` ni perfiles.
- Spring Boot 4 trae Jackson 3: el `ObjectMapper` está en `tools.jackson.databind`; las anotaciones siguen en `com.fasterxml.jackson.annotation`.

## Arquitectura
- Paquete base `com.devsenior.sillon`, organizado por dominio: `compartido/`, `seguridad/`, `auth/`, `salon/`, `usuario/`, `servicio/`, `cliente/`, `cita/`, `publico/`, `pago/`, `chat/`, `ia/`, `admin/`.
- Capas: Controller → Service → Repository. El Controller no tiene lógica de negocio.
- DTOs como `record` en `<dominio>/dto`. Nunca expongas entidades JPA en la API.
- Un mapper propio por dominio (`@Component`), sin librerías de mapeo.
- Inyección por constructor. Nunca `@Autowired` sobre atributos.
- Enums persistidos con `@Enumerated(EnumType.STRING)` y sin tildes (`DUENO`).
- Errores con excepciones propias y un `@RestControllerAdvice` en `compartido/`, con el formato único `codigo, error, mensaje, fecha`.

## Multi-inquilino
- Todo dato se filtra por el `salonId` del usuario autenticado (`UsuarioPrincipal`, recibido con `@AuthenticationPrincipal`). Nunca uses un id de salón que llegue en la URL o en el cuerpo.
- Toda búsqueda por id se hace por id y salón a la vez. Si el dato es de otro salón, responde 404.

## Fechas
- "Hoy" y "ahora" salen siempre del `Clock` del proyecto (zona `America/Bogota`), inyectado por constructor. Nunca `LocalDateTime.now()` sin reloj.

## Código
- Clases, métodos y variables en español.
- Sin Lombok: getters y setters explícitos.
- Validación de entrada con Jakarta Validation en los DTO de request.

## Tests
- JUnit 5 + Mockito. Los tests de los Service no levantan Spring y usan un reloj fijo.
- Ningún test llama a Gemini ni a Stripe reales.
- Nunca modifiques un test para que pase. Si un test falla, explícame si la causa está en el test o en el código y espera mi decisión.
- Un test rojo contra la SPEC es una pregunta de negocio: no la resuelvas tú.

## IA
- Todo proveedor de IA implementa la interfaz `ProveedorIA` en el paquete `ia/`.
- Las llamadas HTTP se hacen con `RestClient`. Sin SDKs de proveedores ni Spring AI.
- La dirección del proveedor con formato OpenAI se lee de `sillon.ia.openai.url`. Nunca la escribas fija en el código.
- Nunca escribas llaves en el código ni en `application.properties`: van en `secrets.properties`, que no puedes leer.
- Nunca registres en logs el mensaje del cliente ni las llaves.
- Los prompts viven en `src/main/resources/prompts/*.txt` y se cargan con `BibliotecaPrompts`. Nunca escribas un prompt dentro de una clase Java ni modifiques un `.txt` sin que te lo pida.
- El texto del cliente va siempre como mensaje, nunca dentro de las instrucciones.
- Toda respuesta JSON de la IA se lee con `LectorJsonIA` y se valida antes de usarla.
- Java calcula (fechas, horas, disponibilidad, dinero, créditos) y la IA solo redacta.
- Ninguna llamada a la IA va dentro de una transacción de base de datos.

## Límites
- No agregues dependencias al `pom.xml` sin preguntarme.
- No modifiques `application.properties` salvo que te lo pida.
- No toques la carpeta `.github/`: ahí vive el calificador.
- Si algo de la SPEC es ambiguo, pregunta antes de suponer.
