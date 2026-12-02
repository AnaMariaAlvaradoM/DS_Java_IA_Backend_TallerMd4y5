# Bitácora de IA · Sillón

Una entrada por cada uso importante de IA, y al menos una por fase en la que la usé.
Si no rechacé ni corregí nada, probablemente no revisé lo suficiente.

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|------|--------------------|-----------------|------------|-----------------------|
| 1 | 0 | Cursor (chat, copiloto) | Inicié la Fase 0 con esta IA como copiloto y soporte para estructurar el proyecto, la configuración, SPEC, AGENTS y bitácora; soy consciente de lo que hace la IA y no dejé que hiciera todo el trabajo | Revisé y entendí cada archivo y propiedad contra la sección 0 del documento; verifiqué que no se subieran secretos, que el proyecto compilara y que los tests pasaran | Rechacé versionar secrets.properties y llaves reales; confirmé que solo se subiera secrets.example.properties y no acepté cambios sin entenderlos |
| 2 | 1 | Cursor (agente, copiloto) | Implementar el formato único de error, el reloj del negocio, Salón, el generador de slug y Usuario; la usé como copiloto y revisé cada cambio | Revisé los códigos HTTP contra el contrato, el mapeo JPA, la zona America/Bogota y que compilara con tests en verde | Rechacé una excepción 400 genérica que no estaba en la tabla; ajusté la normalización del slug para quitar tildes y guiones repetidos |
| 3 | 2 | Cursor (agente, copiloto) | Implementar JWT, roles, registro/login y mi salón; usé la IA como copiloto y revisé cada cambio contra el contrato | Revisé los códigos 201/400/401/403/409, el formato único de error también en seguridad, el aislamiento por salonId del token, BCrypt y los tests en verde | Corregí el filtro para no autenticar usuarios inactivos ni tokens inválidos; ajusté la validación para exigir apertura estrictamente anterior al cierre y que 401/403 salieran con el mismo JSON |
