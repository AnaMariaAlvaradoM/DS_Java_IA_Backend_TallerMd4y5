# AGENTS.md · Reglas para el agente en Sillón

## Contexto
Sillón es un SaaS multi-inquilino en Java 17 + Spring Boot 4.1 + Maven. La fuente de verdad es `SPEC.md`. Si algo no está en la SPEC, pregunta antes de inventar.

## Stack y límites
- Paquete base: `com.devsenior.sillon`.
- Dominios: `compartido`, `seguridad`, `auth`, `salon`, `usuario`, `servicio`, `cliente`, `cita`, `publico`, `pago`, `chat`, `ia`.
- **Prohibido:** Lombok, Spring AI y SDKs de IA. Getters y setters explícitos. Las llamadas a IA son por HTTP con `RestClient`.
- Spring Boot 4 usa Jackson 3: `ObjectMapper` está en `tools.jackson.databind`; solo las anotaciones siguen en `com.fasterxml.jackson.annotation`.
- Configuración solo en `application.properties` (nunca `.yml`, nunca perfiles).
- **No agregues dependencias sin preguntar.** Las únicas extra permitidas: springdoc 3.x, stripe-java y jjwt (api, impl, jackson).
- Enums con `EnumType.STRING`, valores sin tildes.

## Arquitectura
- Controlador → Servicio → Repositorio. DTOs como `record`; mapper propio; nunca exponer entidades.
- Excepciones propias (404, 409, 402, 403, 401, 400 firma, 502, 503) y un único `@RestControllerAdvice` que responde `{codigo, error, mensaje, fecha}`. Los 401 y 403 de seguridad usan el mismo formato.
- Los controladores reciben `@AuthenticationPrincipal UsuarioPrincipal` y pasan su `salonId` al servicio.

## Multi-inquilino (regla de oro)
- **Toda consulta filtra por el salón del usuario autenticado.** Busca por `id` y `salonId` a la vez.
- Nunca confíes en un `salonId` que llegue por URL o cuerpo.
- Dato de otro salón = 404.

## Fechas y negocio
- "Hoy" y "ahora" salen del bean `Clock` (zona `America/Bogota`), inyectado por constructor. Nunca `LocalDateTime.now()` directo.
- Las reglas de agenda viven en una clase sin dependencias de base de datos (`ReglasAgenda`).
- Un solo método privado de agendar para cita del salón y reserva en línea.
- Si devuelves una entidad tras cambiarla, usa `saveAndFlush`.
- Convierte a DTO dentro del método transaccional (evita `could not initialize proxy`).

## IA
- **Java calcula y la IA redacta.** Disponibilidad, precios, fechas y datos de la cita los arma Java.
- Prompts en archivos: `src/main/resources/prompts/` (`recordatorio.txt`, `chatbot.txt`). Nunca en el código.
- Recordatorio pide JSON con clave `mensaje`. Chatbot pide JSON con `respuesta` y `escalar`.
- Orden: validar → verificar créditos → llamar IA → consumir crédito → leer JSON → reglas → responder.
- **Nunca llamar a la IA dentro de una transacción.**
- Créditos: consumo con una sola actualización atómica.
- El texto del cliente nunca va dentro de las instrucciones del prompt.
- La regla anti-promesas se aplica en Java, no solo en el prompt.
- La URL del proveedor viene de `sillon.ia.openai.url`; la de Stripe de `STRIPE_URL_API`. Nunca fijas en código.

## Seguridad y secretos
- JWT stateless, CSRF deshabilitado, BCrypt. Autoridad = `ROLE_` + rol; usa `hasRole` sin prefijo.
- Rutas públicas: `/api/auth/**`, `/api/publico/**`, `/api/pagos/webhook`, `/api/pagos/resultado`, Swagger y `/error`.
- Nunca escribas llaves en el código, en commits ni en prompts. No leas `secrets.properties`.

## Tests
- JUnit 5 + Mockito; los tests de servicio no levantan Spring. Ninguno llama a Gemini ni a Stripe.
- Reloj fijo en los tests de fechas.
- **Nunca modifiques un test para que pase.** Si un test falla, indica si la causa está en el test o en el código y decide contra la SPEC.

## Flujo de trabajo
1. Propón un plan y espera aprobación.
2. Implementa solo la fase pedida.
3. Compila y corre tests al terminar.
4. Un commit por paso en verde.
