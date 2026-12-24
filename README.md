# Sillón API

Servicio backend para la gestión de agendas en negocios de servicios
(barberías, salones, centros de estética). El sistema permite que
múltiples negocios operen sobre una misma instancia manteniendo sus
datos completamente aislados entre sí.

## Enfoque técnico

La aplicación sigue una arquitectura por capas:

- **Controladores**: exponen la API REST y validan la entrada.
- **Servicios**: concentran las reglas de negocio (disponibilidad,
  solapamiento de citas, permisos por rol).
- **Repositorios**: acceso a datos con Spring Data JPA.
- **Seguridad**: autenticación sin estado mediante JWT.

## Aislamiento multi-negocio

Cada registro operativo (servicios, estilistas, clientes y citas)
pertenece a un salón. Todas las consultas se limitan al salón del
usuario autenticado, de modo que ningún negocio puede leer ni
modificar información de otro, aunque compartan la misma base de
datos.

## Autenticación y roles

El acceso se controla con tokens JWT firmados. Cada token lleva la
identidad del usuario, su rol y el salón al que pertenece. La única
parte abierta sin autenticación es la vista pública del salón, que
se resuelve por su `slug`.

## Funcionalidades implementadas

- Registro de salones y usuarios con contraseñas cifradas.
- Configuración del salón: datos del negocio y su página pública.
- Catálogo de servicios con duración y precio por salón.
- Gestión de estilistas y de los clientes del salón.
- Reserva de citas con validación de disponibilidad y de cruces
  de horario.
- Registro y consulta de pagos asociados a las citas.
- Recepción de solicitudes de contacto desde la página pública.

## Stack

- Java 17 y Spring Boot
- Spring Security con JWT
- Spring Data JPA / Hibernate
- MySQL
- Maven

## Ejecución local

Requisitos: JDK 17, Maven y MySQL en ejecución. La base de datos
`sillon_db` se crea automáticamente al arrancar.

Variables de entorno:

| Variable | Descripción |
| --- | --- |
| `SPRING_DATASOURCE_URL` | URL JDBC de MySQL. Por defecto apunta a `sillon_db` en local |
| `SPRING_DATASOURCE_USERNAME` | Usuario de MySQL |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de MySQL |
| `JWT_SECRETO` | Clave de firma de los tokens, mínimo 32 caracteres |

Las variables de base de datos traen valores por defecto para
desarrollo local; en producción se deben definir explícitamente.

Arranque:

    mvn spring-boot:run

La API queda disponible en `http://localhost:8080`.

## Recursos de la API

| Ruta base | Responsabilidad |
| --- | --- |
| `/api/auth` | Registro e inicio de sesión, emisión del JWT |
| `/api/salon` | Configuración del negocio autenticado |
| `/api/servicios` | Catálogo de servicios del salón |
| `/api/estilistas` | Personal que atiende las citas |
| `/api/clientes` | Clientes registrados en el salón |
| `/api/citas` | Reserva, consulta y cancelación de citas |
| `/api/pagos` | Registro y consulta de pagos |
| `/api/solicitudes` | Solicitudes de contacto entrantes |
| `/api/publico/salones/{slug}` | Vista pública del salón para reservar sin cuenta |

## Decisiones de diseño

- **JWT sin sesiones**: la API no guarda estado en el servidor, lo
  que facilita escalar horizontalmente.
- **Un solo esquema para todos los salones**: se eligió aislamiento
  por salón en lugar de una base de datos por cliente, porque reduce
  el costo operativo en esta etapa.
- **Página pública por slug**: cada salón se expone con una URL
  legible, sin revelar identificadores internos.
- **Validación de cruces en el servicio**: la regla de no solapar
  citas vive en la capa de negocio, no en el controlador, para que
  se aplique igual sin importar el punto de entrada.
## Produccion

- **URL de produccion (Render):** https://ds-java-ia-backend-tallermd4y5-b8ez.onrender.com
- **Swagger UI:** https://ds-java-ia-backend-tallermd4y5-b8ez.onrender.com/swagger-ui.html
- **Especificacion OpenAPI JSON:** https://ds-java-ia-backend-tallermd4y5-b8ez.onrender.com/v3/api-docs

## Integraciones

- **Pagos con Stripe:** checkout y confirmacion asincrona mediante
  webhook en `/api/pagos/webhook`.
- **IA:** chatbot de atencion y generacion de recordatorios de citas.
