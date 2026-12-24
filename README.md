# Proyecto Sillón

Sistema de reservas para negocios de belleza y barbería. Cada salón administra su equipo, sus servicios y su agenda desde la API, mientras sus clientes consultan disponibilidad y reservan desde el catálogo público, sin necesidad de crear cuenta.

Desarrollado por **Yanet Posada** como proyecto de backend con Java.

## Para quién es

- **Dueños de salón**: configuran horarios, servicios, estilistas y revisan su agenda y sus pagos.
- **Estilistas**: consultan las citas que tienen asignadas y actualizan su estado.
- **Clientes**: ven el catálogo del salón, revisan horas libres y apartan su cita en línea.
- **Administración**: supervisa los salones registrados en la plataforma.

## Qué hace

- Agenda con control de cruces: no permite dos citas ocupando al mismo estilista a la misma hora.
- Catálogo público por salón, identificado con un slug propio.
- Reservas en línea que llegan como pendientes para que el salón las confirme.
- Planes y créditos: suscripción PRO y paquetes de créditos pagados con Stripe.
- Asistente conversacional que responde con la información real del salón y deriva a una persona cuando no puede resolver.
- Recordatorios de cita generados con IA.
- Separación por salón: cada negocio solo ve y modifica su propia información.

## Con qué está construido

| Pieza | Tecnología |
| --- | --- |
| Lenguaje | Java 17 |
| Framework | Spring Boot |
| Persistencia | Spring Data JPA con MySQL 8 en local |
| Seguridad | JWT con roles DUEÑO, ESTILISTA y ADMIN |
| Pagos | Stripe Checkout y webhooks |
| Inteligencia artificial | Gemini |
| Documentación de la API | Swagger / OpenAPI |
| Pruebas | JUnit 5, Mockito y colección de Postman |
| Empaque | Maven Wrapper y Docker |

## Arquitectura

El código está organizado por capas dentro de `src/main/java`:

- `controller`: recibe las peticiones HTTP y responde en JSON.
- `service`: concentra las reglas del negocio, como la validación de cruces de agenda.
- `repository`: consultas a la base de datos con JPA.
- `model`: entidades del dominio, salón, cita, cliente, servicio, entre otras.
- `dto`: datos que entran y salen de la API, sin exponer las entidades completas.
- `auth`: emisión y validación de tokens JWT.

## Puesta en marcha en local

Requisitos: Java 17 y MySQL 8 corriendo en el puerto 3306.

1. Clona este repositorio y entra a la carpeta del proyecto.
2. Crea tu configuración local desde la plantilla. En Windows:

   Copy-Item secrets.example.properties secrets.properties

3. Ajusta en `secrets.properties` tu usuario y contraseña de MySQL y tus claves de prueba. Ese archivo está en `.gitignore`, nunca se sube.
4. Arranca el servidor:

   .\mvnw.cmd spring-boot:run

5. Abre la documentación interactiva en http://localhost:8080/swagger-ui.html y prueba los endpoints desde ahí o importando la colección de la carpeta `postman/`.

Para correr las pruebas:

.\mvnw.cmd clean test

## Configuración

Estas son las variables que la aplicación espera. En local van en `secrets.properties` y en producción se configuran en el proveedor de despliegue.

| Variable | Para qué sirve |
| --- | --- |
| `PORT` | Puerto donde escucha el servidor |
| `SPRING_DATASOURCE_URL` | Conexión JDBC a la base de datos |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base de datos |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base de datos |
| `JWT_SECRETO` | Clave con la que se firman los tokens |
| `URL_PUBLICA` | Dirección pública usada en los retornos de pago |
| `STRIPE_CLAVE_SECRETA` | Clave de Stripe en modo prueba |
| `STRIPE_SECRETO_WEBHOOK` | Verificación de los avisos de Stripe |
| `STRIPE_PRECIO_PRO` | Precio del plan mensual PRO |
| `STRIPE_PRECIO_CREDITOS` | Precio del paquete de créditos |
| `GEMINI_LLAVE` | Acceso al servicio de IA |

## Rutas de la API

| Área | Ruta | Quién puede usarla |
| --- | --- | --- |
| Registro y acceso | `POST /api/auth/registro`, `POST /api/auth/login` | Público |
| Mi salón | `GET /api/salon`, `PUT /api/salon/configuracion` | DUEÑO |
| Servicios | `GET`, `POST`, `PUT /api/servicios` | DUEÑO y ESTILISTA según la operación |
| Equipo | `GET`, `POST /api/estilistas` | DUEÑO |
| Clientes | `GET /api/clientes` | DUEÑO |
| Agenda | `GET`, `POST /api/citas`, `PATCH /api/citas/{id}/estado` | DUEÑO y ESTILISTA |
| Recordatorios | `POST /api/citas/{id}/recordatorio` | DUEÑO |
| Catálogo público | `GET /api/publico/salones/{slug}` | Público |
| Disponibilidad | `GET /api/publico/salones/{slug}/disponibilidad` | Público |
| Reservas en línea | `POST /api/publico/salones/{slug}/reservas` | Público |
| Asistente | `POST /api/publico/salones/{slug}/chat` | Público |
| Solicitudes | `GET /api/solicitudes`, `PATCH /api/solicitudes/{id}/atendida` | DUEÑO |
| Pagos | `POST /api/pagos/suscripcion`, `POST /api/pagos/creditos` | DUEÑO |
| Avisos de Stripe | `POST /api/pagos/webhook` | Stripe |
| Plataforma | `GET /api/admin/salones` | ADMIN |

El detalle de cada ruta, con ejemplos de petición y respuesta, está en Swagger.

## Estado del proyecto

- Funciona en local con MySQL y Swagger.
- Código publicado en este repositorio, sin claves ni archivos de configuración personales.
- Despliegue propio en la nube: https://sillon-yanet.onrender.com (Swagger: https://sillon-yanet.onrender.com/swagger-ui.html)

## Próximos pasos

- Publicar la API en Render con base de datos en Supabase.
- Conectar el frontend del salón y del catálogo público.
- Agregar capturas y un video corto de demostración a esta documentación.

## Autora

**Yanet Posada** · https://github.com/YanetPosada