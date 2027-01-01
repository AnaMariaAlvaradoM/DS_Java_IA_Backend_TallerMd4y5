# AGENTS - Reglas de desarrollo de Sillón

## 1. Contexto del proyecto

Sillón es una API REST SaaS para gestionar barberías y salones de belleza.

El paquete base es `com.devsenior.sillon`.

Antes de proponer o modificar código, consultar `SPEC.md` y respetar las reglas de negocio, los permisos y el contrato de la API.

No inventar funcionalidades ni cambiar rutas, campos o códigos HTTP.

## 2. Organización del código

Organizar el proyecto por dominios:

- `compartido`: errores, excepciones, reloj y configuración común.
- `seguridad`: JWT, autenticación y autorización.
- `auth`: registro y login.
- `salon`: salones, planes, créditos y configuración.
- `usuario`: usuarios, roles y estilistas.
- `servicio`: catálogo de servicios.
- `cliente`: clientes de cada salón.
- `cita`: agenda, disponibilidad y recordatorios.
- `publico`: operaciones sin autenticación.
- `pago`: Stripe y webhooks.
- `chat`: chatbot y solicitudes de contacto.
- `ia`: proveedores, fallback, prompts y factura.

Utilizar DTOs para las solicitudes y respuestas. No exponer directamente entidades JPA.

No utilizar Lombok, Spring AI ni SDKs de IA. Implementar getters y setters explícitos.

## 3. Seguridad y aislamiento

- Filtrar todos los recursos privados por el `salonId` del usuario autenticado.
- Nunca confiar en un identificador de salón enviado por el cliente.
- Responder HTTP 404 cuando un recurso pertenezca a otro salón.
- Respetar los roles `DUENO`, `ESTILISTA` y `ADMIN`.
- Utilizar BCrypt para almacenar contraseñas.
- No exponer contraseñas ni credenciales en las respuestas.
- Mantener las rutas públicas y protegidas conforme a `SPEC.md`.

## 4. Fechas y reglas de negocio

- Utilizar un bean `Clock` configurado con `America/Bogota`.
- Inyectar el reloj por constructor en los servicios que dependan de fechas.
- No utilizar directamente la hora del servidor para validar citas.
- Implementar las reglas de agenda en Java, nunca mediante IA.
- Respetar las transiciones de estados y los códigos HTTP del contrato.

## 5. Inteligencia artificial

- Java verifica los datos y aplica las reglas de negocio.
- La IA únicamente redacta mensajes y respuestas.
- Guardar los prompts en archivos dentro de `src/main/resources/prompts/`.
- Utilizar `RestClient` para las llamadas HTTP a proveedores.
- Mantener configurable la URL del proveedor compatible con OpenAI.
- Implementar fallback y validar las respuestas JSON.
- Aplicar en Java la regla anti-promesas del chatbot.
- Verificar créditos antes de llamar a IA y consumirlos cuando el proveedor responda.
- Realizar el descuento de créditos de forma atómica.
- No mantener transacciones de base de datos abiertas durante llamadas externas.

## 6. Pruebas y verificación

- Proponer primero un plan de implementación por fase.
- Explicar los archivos que se crearán o modificarán.
- No implementar una fase distinta de la solicitada.
- No modificar un test únicamente para conseguir que pase.
- Si un test falla, identificar la causa y contrastarla con `SPEC.md`.
- Utilizar JUnit 5 y Mockito.
- No realizar llamadas reales a Stripe o Gemini desde tests unitarios.
- Comprobar la compilación y las pruebas antes de considerar completada una fase.
- Revisar los cambios antes de realizar un commit.

## 7. Dependencias y secretos

- No añadir dependencias sin consultar previamente.
- No modificar la carpeta `.github`.
- No introducir contraseñas, tokens ni claves reales en el código o los prompts.
- Mantener `secrets.properties` fuera de Git.
- Utilizar variables de entorno para credenciales y configuración sensible.
- No eliminar ni alterar configuraciones existentes sin justificarlo.

## 8. Forma de trabajo

1. Leer `SPEC.md` y estas reglas antes de comenzar.
2. Presentar un plan limitado a la fase solicitada.
3. Identificar reglas, archivos y pruebas afectados.
4. Implementar únicamente después de revisar el plan.
5. Comprobar el resultado mediante compilación y pruebas.
6. Revisar el diff y explicar cualquier decisión relevante.
7. Registrar el uso importante de IA en `BITACORA-IA.md`.

El desarrollador es responsable de aprobar las decisiones y verificar el resultado. La IA no debe modificar las reglas del negocio por iniciativa propia.