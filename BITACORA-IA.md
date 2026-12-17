# BITACORA-IA.md — Registro de uso de IA en Sillón

Esta bitácora documenta **cómo se usó la IA** en el proyecto: para qué, qué se revisó y qué se rechazó o corrigió. Es evidencia de proceso y se revisa junto con el historial de commits.

## 1. Principios

- **Tú decides y respondes por el resultado; la IA ejecuta lo que ya decidiste.**
- Una entrada por cada uso importante, y **al menos una por cada fase en la que se haya usado IA**.
- Una bitácora **sin nada rechazado ni corregido es una alerta**: ninguna IA acierta siempre.
- Solo se registra lo que realmente ocurrió. No se inventan entradas.
- Nunca se pega una llave o secreto en un prompt.
- Un test rojo no se "arregla" con IA: primero se decide, contra el SPEC, si la causa está en el test o en el código. **Nunca se modifica un test para que pase.**

## 2. Cuándo se usa IA en este proyecto

| Momento | ¿IA? | Condición |
|---|---|---|
| Entender el negocio y redactar el SPEC | Sí, con límites | Chat como entrevistador: que pregunte lo que olvidé. Las reglas oficiales no se cambian |
| Decidir reglas, estados, permisos y planes | No | Ya están en el SPEC; mi trabajo es entenderlas y defenderlas |
| Crear el proyecto | No | Spring Initializr |
| Implementar una fase | Sí | Cursor en Plan → Agent con `SPEC.md` y `AGENTS.md`; yo apruebo el plan |
| Revisar el diff y verificar en Postman | No | Nada se acepta sin entenderlo y probarlo |
| Escribir los prompts del producto | Los escribo yo | La IA puede sugerir redacción, sin cambiar las reglas |
| Decidir los casos de prueba | No | Salen de las reglas de negocio |
| Escribir el código de los tests | Sí | Con la lista de casos que yo definí |
| Depurar un error | Sí, tras mi hipótesis | Primero mi hipótesis escrita; luego Ask/Debug |
| Stripe, Render, Supabase y llaves | No | Nunca pegar una llave en un prompt |
| README | Sí | Verificando que todo lo que diga sea cierto |
| Entender un fallo del calificador | Sí, tras leerlo | Primero leo el mensaje y ubico la regla de negocio |

## 3. Cómo llenar la tabla

| Columna | Qué escribir |
|---|---|
| **#** | Número consecutivo |
| **Fase** | Fase del SPEC (0–13) |
| **Herramienta y modo** | Ej.: Cursor · Plan, Cursor · Agent, Cursor · Ask, Chat del navegador |
| **Para qué la usé** | La tarea concreta, citando reglas del SPEC (R#) |
| **Qué revisé** | Qué comprobé: el plan contra el modelo, el diff línea a línea, filtros por salón, ejecución real de tests o Postman |
| **Qué rechacé o corregí** | Lo que la IA hizo mal o de más, y cómo lo resolví. Si no hubo nada, explica por qué (y desconfía) |

**Ejemplo de formato** (ficticio; no lo copies como si fuera tuyo):

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|---|---|---|---|---|
| E1 | 4 | Cursor · Plan → Agent | Implementar agendar y cambiar estado (R8–R13) | El orden de validaciones contra SPEC §13, que el cruce usara solo `PENDIENTE`/`CONFIRMADA` y que cada consulta filtrara por salón | El agente usó `LocalDateTime.now()`: lo reemplacé por el `Clock`. También dejó una consulta de citas sin filtro por salón: la corregí |

## 4. Registro

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|---|---|---|---|---|
| 1 | 0 | | | | |
| 2 | 1 | | | | |
| 3 | 2 | Cursor · Agent | Completar usuarios de la fase 2: GET /api/usuarios/yo, GET /api/usuarios y PATCH /api/usuarios/{id}/activo (R1) | Que el salonId salga del principal, que el DTO no tenga password y que un usuario de otro salón responda 404 | No cambié el login inactivo: sigue en 401 genérico, como pide AGENTS. No existe GET /api/usuario, así que no dupliqué esa ruta |
| 4 | 3 | Cursor · Agent | Catálogo, estilistas, asignación de servicios y clientes de solo lectura (R1, R3, R6, R7, R12) | Orden 402 → 409 → 404, filtro por salón, horario inválido sigue en 409 y `.\mvnw.cmd test` | El primer test de cliente buscaba un teléfono distinto al normalizado: lo alineé. `.\mvnw.cmd clean test` no pudo borrar `target` porque el directorio estaba bloqueado; sin clean, la suite terminó en verde |
| 5 | 4 | Cursor · Agent | Clientes, citas, reglas de agenda, disponibilidad y reservas públicas (R1, R8–R14). SPEC fase 4: PENDIENTE/SALON, PENDIENTE/EN_LINEA, 90 días e intervalo | Filtro por salón, un solo método `agendar`, domingo y desalineación en 400, solapamiento en 409. `.\mvnw.cmd clean test` falló al borrar `target\classes\com\devSenior\sillon\auth\controlador` (directorio bloqueado). Después, `.\mvnw.cmd test` terminó BUILD SUCCESS: 42 tests, 0 fallos | AGENTS y README aún decían cita de salón CONFIRMADA y horario 409. Se alinearon al SPEC. El inicio 10:45 con intervalo de 30 no es un hueco válido: la cita consecutiva alineada queda en 11:00 |
| 6 | 5 | Cursor · Agent | Motor de IA, créditos atómicos, recordatorio, chatbot y solicitudes (R19–R22). Ruta `POST /api/publico/salones/{slug}/chat` | El crédito se descuenta después de un JSON válido. 502 y 503 no descuentan. La llamada HTTP queda fuera de la transacción. `.\mvnw.cmd test` terminó con código 0 y el contexto cargó 6 repositorios, incluida `solicitudes_contacto` | No había código de Atiende para copiar: el motor se escribió para Sillón. El descuento quedó después de validar el JSON, porque descontarlo antes haría fallar el 502. `GET /api/solicitudes` acepta `estado` opcional; sin ese parámetro devuelve todas, como pide el SPEC |
| 7 | 6 | Cursor · Agent | Pagos Stripe en modo prueba: Checkout PRO y paquete, webhook firmado e idempotente, resultado público (R16–R18) | Rutas de SPEC §6.2, créditos `sillon.creditos.pro=300` y `paquete=200`, firma 400, evento repetido sin sumar, cancelación a GRATIS. `.\mvnw.cmd "-Dtest=AplicadorWebhookTest,PagoServicioTest,VerificadorFirmaStripeTest" test` terminó BUILD SUCCESS: 12 tests, 0 fallos | El bloque final del SPEC pedía +100/+50 y las rutas `/api/pagos/checkout` y `/api/stripe/webhook`. No se usaron: el contrato §6.2, R18 y la seguridad ya existente usan +300/+200 y `/api/pagos/*`. Un evento sin `api_version` hacía fallar `getObject()`; se deserializa sin verificar la versión y queda el ERROR en el log |
| 8 | 7 | Cursor · Agent | Administración: GET /api/admin/salones para el rol ADMIN (R1 y matriz §3). Sin reportes | El salonId no entra por la petición. La respuesta reutiliza SalonRespuesta y no incluye stripeSuscripcionId. `.\mvnw.cmd "-Dtest=SalonServicioAdminTest" test` terminó BUILD SUCCESS: 1 test, 0 fallos | No se implementaron indicadores: AGENTS los deja para después de la Fase 8. No se creó un endpoint para asignar ADMIN. El 403 de DUENO y ESTILISTA no se ejecutó contra MySQL: la última carga de contexto falló por Access denied de root |
| 9 | 8 | Cursor · Agent | Límite de 30 peticiones por minuto, trazas apagadas, Swagger titulado, Dockerfile y colección Postman. El chatbot ya existía: el historial pasa a un solo mensaje y el prompt pide JSON con respuesta y escalar | `.\mvnw.cmd "-Dtest=VentanaLimiteTest,FiltroLimitePeticionesTest,BibliotecaPromptsTest,ChatServicioTest" test` terminó BUILD SUCCESS. No se ejecutó Docker ni el contexto con MySQL. No hay URL de Render | No se creó application-prod.properties: AGENTS prohíbe perfiles. No se cambió la cita de salón a CONFIRMADA. La colección Postman cubre las 7 carpetas, no los 52 escenarios oficiales porque el SPEC actual no los enumera |
| 10 | 4 | Cursor · Agent | Corrección de la evaluación: cita de salón CONFIRMADA/SALON (R11); pasado, domingo y fuera de horario en 409 (R9). Tests del chatbot y colección Postman de 53 peticiones | `.\mvnw.cmd "-Dtest=ReglasAgendaTest,CitaServicioTest,ChatbotCasosTest,ChatServicioTest" test` terminó BUILD SUCCESS: 21 pruebas, 0 fallos. `.\mvnw.cmd test` compiló 132 fuentes y terminó 90 pruebas, 0 fallos y 6 errores de contexto por Access denied de MySQL. `.\mvnw.cmd clean test` no pudo borrar `target\maven-archiver`. `.\mvnw.cmd -DskipTests package` generó `target\sillon-0.0.1-SNAPSHOT.jar` | El checklist del SPEC en la fase 4 pedía PENDIENTE y 400. Prevalecen R9 y R11, que coinciden con la evaluación. No se inventó la URL de Render ni se comprobó el 503 en el servicio desplegado |
| 11 | 9 | Cursor · Agent | Diagnóstico del 503 de Render y entornos que el calificador no contaba | `GET /v3/api-docs` respondió 200 con JSON de Sillón API. Registro 201, correo repetido 409, datos inválidos 400 nombrando email y password, login 200, contraseña incorrecta 401, salón sin token 401, salón 200 con plan GRATIS y creditosIa 10, horario 200 con intervalo 30, apertura posterior al cierre 409 | El 503 de la evaluación ya no se reproduce: la app está en marcha y Supabase acepta el registro. El chequeo de entornos solo cuenta archivos `*.postman_environment.json` dentro de `postman/`; los YAML no suman. Se cerró la llave que faltaba en `sillon.ia.gemini.llave` |
| 12 | 7 | Cursor · Agent | El único chequeo rojo del calificador es «Todos los tests pasan». El mismo commit pasó el 28 de noviembre y falló el 6 de diciembre | `AgendaPublicaIntegracionTest.citasReservasYAislamiento` citaba el 2026-12-01. Ese día ya es pasado, así que crear la cita responde 409 y el inicio 10:15 responde 409 en lugar de 400. Las fechas del test ahora salen del reloj de America/Bogota: día hábil futuro, próximo domingo y día 91 | La corrida local `.\mvnw.cmd "-Dtest=AgendaPublicaIntegracionTest" test` compiló el test y falló al abrir MySQL: Access denied for user root. No se leyó secrets.properties. Docker no estaba en marcha |
| 13 | 3 | Cursor · Agent | El ejercicio 03 del calificador quedó en 33/34. La aserción que compara fechas exige que `fechaActualizacion` sea posterior a `fechaCreacion` | Al confirmar, ambas fechas se truncan al segundo. Si el cambio ocurre en el mismo segundo, la comparación del calificador falla. `cambiarEstado` avanza un segundo cuando el reloj no ha cambiado de segundo | No se tocaron estados, cruces ni códigos HTTP |
| 13 | 12 | | | | |
| 14 | 13 | | | | |

> Agrega filas según avances: varias por fase si hubo varios usos importantes.

## 5. Depuración con hipótesis

Antes de pedir ayuda con un error, escribe tu hipótesis. Después registra el resultado.

| # | Fase | Síntoma (mensaje exacto) | Mi hipótesis | Qué propuso la IA | Causa real | Resolución |
|---|---|---|---|---|---|---|
| | | | | | | |

## 6. Decisiones técnicas relevantes

Decisiones que no están en el SPEC o que lo precisan (nunca contradicen reglas oficiales).

| Fecha | Fase | Decisión | Motivo | ¿Actualicé el SPEC? |
|---|---|---|---|---|
| 2026-11-18 | 6 | Webhook: si el objeto del evento viene vacío o la versión de API no se puede comparar, se deserializa sin verificar la versión y se registra un ERROR | La librería de Stripe lanza un error cuando `api_version` no coincide o falta; el efecto del pago no puede depender de esa versión | No |
| | | | | |

## 7. Fallos del calificador

| Fecha | Criterio | Mensaje del calificador | Regla de negocio afectada | Causa | Corrección | Nota antes → después |
|---|---|---|---|---|---|---|
| | | | | | | |

## 8. Rechazos y correcciones frecuentes (guía para revisar)

Cosas que suelen salir mal con un agente y conviene vigilar:

- Consultas sin filtro por salón, o `salonId` tomado de la URL o del cuerpo (R1).
- `now()` sin `Clock` (R15).
- Entidades JPA devueltas en respuestas.
- Reglas de negocio dentro de controladores.
- Lombok, Spring AI o dependencias no aprobadas.
- Llamada a la IA dentro de una transacción; crédito descontado antes de la respuesta o sin atomicidad (R19).
- Prompt con claves JSON distintas a `mensaje` o `respuesta`/`escalar`.
- Regla anti-promesas dejada solo en el prompt, sin validación en Java (R22).
- URL de Stripe o de la IA escrita fija en el código.
- Tests modificados para que pasen.
- Imports de `com.devsenior.atiende` o `com.fasterxml.jackson.databind`.
- Secretos o llaves de ejemplo reales en archivos versionados.

## 9. Pendientes

- [ ] 
- [ ] 

## 10. Verificación final de la bitácora

- [ ] Hay al menos una entrada por cada fase donde usé IA.
- [ ] Hay entradas con algo rechazado o corregido.
- [ ] Todo lo registrado ocurrió de verdad.
- [ ] No aparece ninguna llave, secreto ni dato personal real.
- [ ] Las entradas coinciden con el historial de commits.