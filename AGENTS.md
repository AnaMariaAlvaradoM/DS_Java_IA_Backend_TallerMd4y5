# Reglas para el agente · Sillón

Lee SPEC.md antes de cualquier cambio. Es la fuente de verdad.

## Stack
- Java 17, Spring Boot 4.1, Maven, Spring Data JPA.
- MySQL en local, PostgreSQL (Supabase) en producción.
- Sin Lombok, Spring AI ni SDKs de IA. Getters y setters explícitos.
- IA por HTTP con RestClient. Jackson 3 (`tools.jackson`).
- No agregues dependencias sin preguntar.

## Estructura
Paquete base `com.devsenior.sillon`, organizado por dominios: compartido, seguridad, auth, salon, usuario, servicio, cliente, cita, publico, pago, chat, ia.

## Código
- DTOs como records y mapper propio. Nunca devuelvas entidades.
- Inyección por constructor.
- Enums como `EnumType.STRING`, sin tildes.
- Todo dato se filtra por el salón del usuario autenticado. Nunca uses un salonId que llegue en la URL o el cuerpo. En rutas públicas, el salón sale del slug.
- "Hoy" y "ahora" salen del `Clock` inyectado.
- Errores con el formato único: codigo, error, mensaje, fecha.
- Respeta el contrato de SPEC.md al pie de la letra.

## IA del producto
- Java calcula y verifica; la IA solo redacta.
- Prompts en `src/main/resources/prompts`.
- Ninguna llamada a la IA dentro de una transacción.

## Forma de trabajo
- Presenta un plan y espera aprobación antes de editar.
- Una fase a la vez.
- Nunca modifiques un test para que pase: explica si la causa está en el test o en el código.
- Nunca leas ni escribas `secrets.properties`, llaves o archivos `.env`.
- No modifiques `.github`.