# BITÁCORA DE IA · Proyecto Sillón

Registro del uso estratégico de herramientas de IA durante el desarrollo de Sillón.

| # | Fase | Herramienta y modo | Para qué la usaste | Qué revisaste | Qué rechazaste o corregiste |
|---|---|---|---|---|---|
| 1 | Fase 1 | Antigravity (agente) | Crear paquetes `compartido`, `salon` y `usuario` (errores, `Clock`, `Salon`, `ConfiguracionSalon`, `GeneradorSlug`, `Usuario`). | Revisé entidades, enums sin tildes, ausencia de Lombok y el arranque con `.\mvnw.cmd spring-boot:run`. | Confirmé mantener la relación `@ManyToMany` de estilistas fuera de Fase 1 para respetarla en la Fase 3 según el enunciado. |
