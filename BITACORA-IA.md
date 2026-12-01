# Bitácora de IA · Sillón

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|------|--------------------|-----------------|------------|-----------------------|
|   |      |                    |                 |            |                       |
| 2 | Fase 1 (Base SaaS: salones, usuarios y errores) | Cursor / Antigravity (Modo Plan -> Agent) | Diseñar el plan de arquitectura e implementar los paquetes `compartido`, `salon` y `usuario` con manejo global de errores, bean `Clock` y generación de slugs. | El plan propuesto y el diff generado contra `SPEC.md`: nombres exactos de campos (`creditosIa`, `stripeSuscripcionId`), enums sin tildes (`DUENO`), getters/setters explícitos sin Lombok, ausencia de clases de seguridad/JWT y compilación limpia con Maven. | Ningún cambio rechazado en esta fase; el plan y el código generado cumplieron desde el primer intento con el contrato, el modelo de datos y las reglas de `AGENTS.md`. |