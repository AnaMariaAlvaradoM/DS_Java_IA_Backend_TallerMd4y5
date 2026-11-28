# Bitácora de uso de IA · Sillón

Una entrada por cada uso importante de IA durante el proyecto. Yo decido y respondo por el resultado; la IA ejecuta lo que ya decidí.

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|---|---|---|---|---|
| 1 | 1 | Agente de IA en el IDE · Plan → Agent | Plan de la Fase 1 (compartido, salon y usuario) a partir de SPEC.md y AGENTS.md | El plan contra el modelo de datos: atributos de Salon, ConfiguracionSalon como @Embeddable y la relación muchos a uno de Usuario | La fecha de creación del salón venía con la hora del servidor; la cambié para que use el Clock del proyecto (zona America/Bogota), porque Render corre en UTC |
| 2 | 2 | Agente de IA en el IDE · Plan → Agent | Plan de seguridad: UsuarioPrincipal con salonId, servicio JWT, filtro y reglas por rol | Que las reglas de acceso coincidan con la tabla de roles de la SPEC y que /error sea pública | El filtro quedaba registrado dos veces (como @Component y dentro de la cadena); desactivé su registro automático. Además las respuestas 401/403 salían sin cuerpo: agregué el punto de entrada y el manejador de acceso denegado con el formato único de error |
| 3 | 3 | Agente de IA en el IDE · Plan → Agent | Servicios, estilistas con muchos a muchos (estilista_servicios) y clientes con "buscar o crear" | El orden de validaciones al crear un estilista que dejé escrito en la SPEC (plan → correo → servicios) y que la respuesta no incluya la contraseña | El agente validaba primero los servicios y después el límite del plan; lo reordené según la SPEC. También ignoraba los servicioIds repetidos al comparar cantidades, lo que daba un 404 falso: ahora se comparan ids únicos |
