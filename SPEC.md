# SPEC · Sillón · Fase 0: cimientos y contrato transversal

## Problema
Antes de escribir lógica de negocio, la API necesita una base consistente: manejo único de errores, zona horaria fija de Colombia (el servidor en Render corre en UTC) y separación segura de secretos.

## Objetivo de la fase 0
Dejar lista la estructura de paquetes, el formato único de error, el reloj en zona horaria `America/Bogota` y la configuración de secretos fuera de Git.

## Fuera de alcance (llega después)
- Endpoints de negocio, entidades de dominio, JWT, Stripe e IA.

## Reglas transversales (aplican a todas las fases)
1. **Fechas y horas:**
    - Fechas: `AAAA-MM-DD`.
    - Fecha y hora: `AAAA-MM-DDTHH:mm:ss` (ej. `2026-10-20T10:30:00`).
    - Horas: `HH:mm` al recibir; Jackson devuelve `HH:mm:ss`.
    - "Hoy" y "ahora" se calculan siempre en `America/Bogota`.
2. **Precios:** números enteros en pesos colombianos (COP), sin puntos ni decimales (ej. `35000`).
3. **Formato único de error:** todos los errores (incluidos 401 y 403) devuelven:

| Campo | Contenido |
|---|---|
| `codigo` | Número HTTP (ej. `409`) |
| `error` | Nombre estándar HTTP (ej. `Conflict`) |
| `mensaje` | Explicación en español. En validaciones: campos y mensajes separados por `;` |
| `fecha` | Fecha y hora del error (`AAAA-MM-DDTHH:mm:ss`) |

4. **Mapa oficial de códigos HTTP:**
    - `400`: datos inválidos, JSON mal formado, parámetro faltante, firma de webhook inválida.
    - `401`: sin token, token inválido o credenciales incorrectas.
    - `402`: límite del plan `GRATIS` o salón sin créditos de IA.
    - `403`: el rol no tiene permiso, o un estilista intenta una transición que no le corresponde.
    - `404`: no existe, o pertenece a otro salón.
    - `409`: choca con una regla de negocio (cruce, horario, transición, correo repetido, plan ya activo).
    - `502`: Stripe o la IA respondieron algo que no se pudo usar.
    - `503`: ningún proveedor de IA está disponible.
5. **Secretos:** las llaves viven en `secrets.properties` (ignorado en `.gitignore`) o en variables de entorno en Render.

## Criterios de aceptación
- [ ] La aplicación arranca sin errores con los paquetes definidos en `AGENTS.md`.
- [ ] Un error de validación o una excepción no controlada devuelve el JSON con `codigo`, `error`, `mensaje` y `fecha`.
- [ ] El reloj de la aplicación devuelve la hora de Colombia independientemente de la zona horaria del sistema.
- [ ] `secrets.properties` está en `.gitignore` y no aparece en `git status`.


# SPEC · Sillón · Fase 1: autenticación, salones y aislamiento

## Problema
Múltiples salones usarán la misma plataforma. Cada salón necesita registrarse, iniciar sesión, configurar su horario y tener garantía absoluta de que nadie ve ni toca datos de otro salón.

## Objetivo de la fase 1
Implementar registro, login con JWT, configuración del salón, aislamiento multi-inquilino y vista administrativa de salones.

## Fuera de alcance (llega después)
- Servicios, estilistas, clientes, citas, portal público, pagos e IA.

## Reglas de negocio
1. **Aislamiento:** todo dato pertenece a un salón. Un usuario nunca ve ni modifica datos de otro salón; cualquier intento responde **404** (como si no existiera).
2. **Registro:** crea el salón y su dueño (`DUENO`) al mismo tiempo, en plan `GRATIS`, con **10 créditos de IA** y el horario por defecto (`08:00` a `19:00`, `abreDomingos: false`, `intervaloMinutos: 30`).
3. **Correo único:** único en toda la plataforma. Si ya existe → **409**.
4. **Slug:** identificador para la URL pública generado desde `salonNombre`, en minúsculas, sin tildes ni espacios. Si ya existe, se le agrega un número.
5. **Horario:** `horaApertura` debe ser anterior a `horaCierre` (**409**). `intervaloMinutos` debe estar entre `15` y `60` (**400**).
6. **Seguridad:** todas las rutas no públicas reciben el token en la cabecera `Authorization` con formato `Bearer <token>`. Los errores `401` y `403` usan el formato único de error (`codigo`, `error`, `mensaje`, `fecha`).

## Endpoints

| Método | Ruta | Rol | Request | Respuesta |
|---|---|---|---|---|
| POST | `/api/auth/registro` | Público | `salonNombre` (máx. 100), `ciudad` (máx. 60), `direccion` (máx. 150), `telefono` (máx. 30), `nombre` (máx. 100), `email` (formato válido), `password` (8 a 72) | `201`: `token`, `tipo` (`"Bearer"`), `expiraEnMinutos`, `usuarioId`, `nombre`, `rol`, `salonId`, `salonSlug` · `400` · `409` |
| POST | `/api/auth/login` | Público | `email`, `password` | `200`: mismo objeto del registro · `401` |
| GET | `/api/salon` | `DUENO` | — | `200`: `id`, `nombre`, `slug`, `ciudad`, `direccion`, `telefono`, `plan`, `creditosIa`, `configuracion` (`horaApertura`, `horaCierre`, `abreDomingos`, `intervaloMinutos`), `fechaCreacion` |
| PUT | `/api/salon/configuracion` | `DUENO` | `horaApertura`, `horaCierre`, `abreDomingos`, `intervaloMinutos` (15 a 60), todos obligatorios | `200`: salón actualizado · `400` · `409` si abre después de cerrar |
| GET | `/api/admin/salones` | `ADMIN` | — | `200`: lista de todos los salones de la plataforma · `403` para cualquier otro rol |

## Criterios de aceptación
- [ ] Registrar un salón devuelve `201` con JWT (`tipo: "Bearer"`), plan `GRATIS`, 10 créditos de IA y horario `08:00` a `19:00` sin domingos e intervalo de 30 minutos.
- [ ] Registrar un correo ya existente devuelve `409`.
- [ ] Dos salones con el mismo nombre generan slugs distintos (ej. `mi-salon` y `mi-salon-2`).
- [ ] Iniciar sesión con credenciales inválidas devuelve `401` con el formato único de error.
- [ ] Configurar `horaApertura` posterior o igual a `horaCierre` devuelve `409`; un intervalo fuera de `15..60` devuelve `400`.
- [ ] Un usuario con rol `DUENO` que consulta `/api/admin/salones` recibe `403` con el formato único de error.