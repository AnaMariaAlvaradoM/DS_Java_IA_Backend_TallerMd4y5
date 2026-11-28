# Bitácora de uso de IA · Sillón

Una entrada por cada uso importante de IA durante el proyecto. Yo decido y respondo por el resultado; la IA ejecuta lo que ya decidí.

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|---|---|---|---|---|
| 1 | 1 | Agente de IA en el IDE · Plan → Agent | Plan de la Fase 1 (compartido, salon y usuario) a partir de SPEC.md y AGENTS.md | El plan contra el modelo de datos: atributos de Salon, ConfiguracionSalon como @Embeddable y la relación muchos a uno de Usuario | La fecha de creación del salón venía con la hora del servidor; la cambié para que use el Clock del proyecto (zona America/Bogota), porque Render corre en UTC |
