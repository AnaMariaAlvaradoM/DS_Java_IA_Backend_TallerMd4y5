# Bitácora de IA

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|------|--------------------|-----------------|------------|------------------------|
| 1 | 0 | Chat de Claude, entrevistador | Redactar SPEC.md y AGENTS.md | Que las reglas coincidieran con el PDF | Mantuve Java 17 aunque mi JDK es 25 |
| 2 | 0 | Chat de Claude | Configuración de secretos y properties | Que no quedaran claves en archivos que se suben | La clave de MySQL estaba en application.properties; la moví a secrets.properties |
| 3 | 1-2 | Chat de Claude, código | Fases 1 y 2: errores, JWT, registro y login | Que compile, que la app arranque y las respuestas 401 y 403 en JSON | Faltaban Rol, ConfiguracionSolicitud y el cuerpo de UsuarioDetallesServicio; los completé |