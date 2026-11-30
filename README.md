# 💈 Sillón — API REST

**Proyecto integrador · Módulos 4 y 5 · Java AI Engineer · Dev Senior Code**

**Desarrollador:** Cesar Augusto Uribe C
**API:** Sillón API · Versión 1.0.0

## 1. Descripción del proyecto

Sillón es una aplicación SaaS multiinquilino para la administración de barberías y salones de belleza. Permite gestionar servicios, estilistas, clientes y reservas, incorporar asistentes de inteligencia artificial y comercializar suscripciones y créditos mediante Stripe.

La solución se implementa como una API REST con reglas de negocio, autenticación JWT, aislamiento de información entre salones, pruebas automatizadas y documentación OpenAPI.

## 2. URLs del proyecto

| Recurso | Dirección |
|---|---|
| API en producción | https://sillon-devsenior.onrender.com |
| Swagger en producción | https://sillon-devsenior.onrender.com/swagger-ui/index.html |
| OpenAPI en producción | https://sillon-devsenior.onrender.com/v3/api-docs |
| API local | http://localhost:8080 |
| Swagger local | http://localhost:8080/swagger-ui/index.html |
| OpenAPI local | http://localhost:8080/v3/api-docs |

**Estado del despliegue:** el servicio fue configurado en Render, pero actualmente presenta un problema de negociación SSL/TLS al conectar con la base de datos PostgreSQL de Supabase. Por esta razón, la disponibilidad de la API y Swagger en producción no está confirmada. Existe una solicitud de soporte pendiente con Render.

## 3. Tecnologías utilizadas

| Componente | Tecnología |
|---|---|
| Lenguaje | Java 25 |
| Framework | Spring Boot 4.1.x |
| Construcción | Maven y Maven Wrapper |
| Persistencia | Spring Data JPA |
| Base de datos local | MySQL 8 |
| Base de datos de producción | PostgreSQL en Supabase |
| Autenticación y autorización | Spring Security, JWT y roles |
| Integración de pagos | Stripe Checkout y webhooks |
| Inteligencia artificial | Proveedores compatibles con la integración HTTP configurada |
| Cliente HTTP | Spring RestClient |
| Documentación | Swagger / OpenAPI |
| Pruebas | JUnit, Mockito y Postman |
| Contenedores | Docker |
| Plataforma de despliegue | Render |

## 4. Funcionalidades

### Gestión de salones

- Registro de salones y propietarios.
- Inicio de sesión con JWT.
- Configuración del horario de funcionamiento.
- Planes GRATIS y PRO.
- Aislamiento de información entre salones.

### Catálogo, personal y agenda

- Administración de servicios y estilistas.
- Consulta de clientes.
- Creación y consulta de citas.
- Validación de horarios, disponibilidad y conflictos.
- Transiciones controladas de estados de las citas.
- Reservas públicas mediante el identificador del salón.

### Inteligencia artificial

- Generación de recordatorios con información verificada de la cita.
- Asistente conversacional que utiliza información del salón.
- Escalamiento de solicitudes que requieren intervención humana.
- Validación de respuestas JSON.
- Consumo y control de créditos de IA.
- Registro de información de facturación de las respuestas.

El sistema genera el contenido de los recordatorios, pero no envía automáticamente mensajes de WhatsApp o correo electrónico.

### Pagos

- Creación de sesiones de Stripe Checkout para el plan PRO.
- Compra de paquetes de créditos de IA.
- Recepción y validación de webhooks.
- Procesamiento de eventos de suscripción y pago.

## 5. Arquitectura y seguridad

Sillón utiliza una arquitectura organizada por dominios funcionales, con controladores REST, servicios de negocio, repositorios JPA, entidades y objetos de transferencia de datos.

La seguridad se fundamenta en autenticación JWT y autorización por roles:

| Rol | Responsabilidad |
|---|---|
| DUENO | Administración de su salón, servicios, personal, agenda y pagos |
| ESTILISTA | Consulta y actualización autorizada de sus citas |
| ADMIN | Consulta administrativa de los salones de la plataforma |
| Público | Registro, inicio de sesión, consulta del catálogo y reservas públicas |

Los recursos de un salón no deben ser accesibles desde otro. Los permisos de cada operación se verifican en la API.

## 6. Ejecución local

### 6.1. Requisitos

Para ejecutar el proyecto localmente se necesita:

- JDK 25.
- MySQL Server 8 en ejecución.
- Maven Wrapper incluido en el repositorio.
- Puerto 8080 disponible.
- Configuración local de credenciales.
- Stripe CLI para recibir eventos de Stripe durante las pruebas locales que requieren webhooks.

### 6.2. Configuración

1. Clonar el fork del proyecto.
2. Abrir la carpeta raíz, donde se encuentra `pom.xml`.
3. Verificar que MySQL esté ejecutándose.
4. Crear el archivo local `secrets.properties` tomando como referencia `secrets.example.properties`.
5. Configurar los valores locales requeridos por la aplicación.

El archivo `secrets.properties` contiene información privada y está excluido del control de versiones.

La aplicación utiliza la base de datos local `sillon_db`, configurada para su creación a través de la conexión de la aplicación cuando corresponde.

### 6.3. Compilar y ejecutar pruebas

En Windows PowerShell:

```powershell
.\mvnw.cmd test
```

### 6.4. Iniciar la aplicación

```powershell
.\mvnw.cmd spring-boot:run
```

Una vez iniciada correctamente, consultar:

```text
http://localhost:8080/swagger-ui/index.html
```

### 6.5. Probar eventos de Stripe en local

Para recibir webhooks reales de Stripe en una instalación local se requiere una sesión autenticada de Stripe CLI y el reenvío de eventos hacia el endpoint de la aplicación:

```powershell
stripe listen --forward-to localhost:8080/api/pagos/webhook
```

El secreto de firma suministrado por Stripe CLI debe coincidir con la configuración local del webhook.

**Limitación verificada:** fue posible completar un checkout de prueba con Stripe, pero no se consiguió establecer el flujo local de recepción de webhooks mediante Stripe CLI por una restricción de acceso a la cuenta de Stripe. Por lo tanto, no se confirmó la activación del plan PRO mediante ese pago manual.

La validación automatizada de webhooks forma parte de las pruebas del proyecto.

## 7. Documentación de endpoints

### Autenticación

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/auth/registro` | Registrar un salón y su propietario |
| POST | `/api/auth/login` | Iniciar sesión |

### Salón

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/salon` | Consultar información del salón autenticado |
| PUT | `/api/salon/configuracion` | Actualizar el horario y la configuración |

### Servicios, estilistas y clientes

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/servicios` | Crear un servicio |
| GET | `/api/servicios` | Listar servicios |
| PUT | `/api/servicios/{id}` | Actualizar un servicio |
| POST | `/api/estilistas` | Registrar un estilista |
| GET | `/api/estilistas` | Listar estilistas |
| GET | `/api/clientes` | Listar clientes |

### Agenda e inteligencia artificial

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/citas` | Crear una cita |
| GET | `/api/citas?fecha=AAAA-MM-DD` | Consultar la agenda de una fecha |
| PATCH | `/api/citas/{id}/estado` | Cambiar el estado de una cita |
| POST | `/api/citas/{id}/recordatorio` | Generar un recordatorio mediante IA |

### API pública

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/publico/salones/{slug}` | Consultar información pública del salón |
| GET | `/api/publico/salones/{slug}/disponibilidad` | Consultar horarios disponibles |
| POST | `/api/publico/salones/{slug}/reservas` | Crear una reserva en línea |
| POST | `/api/publico/salones/{slug}/chat` | Consultar el chatbot del salón |

### Solicitudes del chatbot

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/solicitudes` | Listar solicitudes de atención |
| PATCH | `/api/solicitudes/{id}/atendida` | Marcar una solicitud como atendida |

### Pagos

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/pagos/suscripcion` | Crear una sesión de suscripción PRO |
| POST | `/api/pagos/creditos` | Crear una sesión para comprar créditos |
| POST | `/api/pagos/webhook` | Recibir eventos de Stripe |
| GET | `/api/pagos/resultado?estado=` | Consultar el resultado de retorno de Checkout |

### Administración

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/admin/salones` | Consultar los salones registrados |

Las operaciones protegidas requieren la cabecera:

```text
Authorization: Bearer <token-JWT>
```

El esquema aparece en Swagger con el nombre **Bearer JWT**.

## 8. Pruebas automatizadas y evidencia ejecutable

El proyecto dispone de pruebas JUnit y una colección Postman propia para validar el comportamiento de la API.

### 8.1. Colección Postman

La carpeta `postman/` contiene:

```text
postman/
├── sillon.postman_collection.json
├── local.postman_environment.json
└── produccion.postman_environment.json
```

La colección cuenta con **55 peticiones, organizadas en siete carpetas, con scripts de prueba automatizados**.

Los entornos permiten seleccionar la URL base local o de producción.

### 8.2. Organización de la colección

| Carpeta | Contenido |
|---|---|
| 1 | Registro, login y configuración |
| 2 | Catálogo y equipo |
| 3 | Agenda: reservas, cruces y estados |
| 4 | Aislamiento entre salones y roles |
| 5 | IA: recordatorio y chatbot |
| 6 | Pagos con Stripe (modo prueba) |
| 7 | Después de pagar (manual) |

### 8.3. Instrucciones para ejecutar Postman

1. Importar la colección `sillon.postman_collection.json`.
2. Importar los entornos local y producción.
3. Seleccionar el entorno local.
4. Iniciar la API y configurar los servicios externos requeridos.
5. Abrir **Run collection**.
6. Ejecutar las carpetas 1 a 6, en orden.
7. Revisar los resultados de las pruebas.
8. Cuando la API de Render esté operativa, repetir la ejecución con el entorno de producción.

La carpeta 7 se ejecuta después de confirmar manualmente el pago del plan PRO y de que el webhook actualice el salón.

### 8.4. Datos de prueba de Stripe

Para pagos realizados exclusivamente en el entorno de pruebas de Stripe:

```text
Tarjeta: 4242 4242 4242 4242
Vencimiento: fecha futura válida
CVC: cualquier valor válido de tres dígitos
```

No se deben utilizar tarjetas reales para la validación académica.

### 8.5. Resultados obtenidos

| Validación | Resultado |
|---|---|
| Archivos JSON de Postman | 3 archivos validados |
| Peticiones de la colección | 55 |
| Peticiones con scripts | 55 |
| Aserciones de la ejecución integral | 108 aprobadas de 111 |
| Pruebas JUnit de IA ejecutadas | 57 aprobadas de 57 |
| Suite JUnit completa, última ejecución registrada | 239 pruebas aprobadas |
| Checkout en modo de pruebas | Sesión creada y pago de prueba completado |
| Activación PRO tras pago manual | No confirmada |
| API en Render | Pendiente por conexión SSL/TLS a Supabase |

Las tres aserciones fallidas de Postman corresponden a la verificación del plan PRO y a la creación de un tercer estilista después del pago manual. No se confirmó la recepción y el procesamiento del webhook correspondiente.

El calificador automático de GitHub proporciona la evaluación oficial del proyecto y puede ejecutar sus propios simuladores de Stripe e inteligencia artificial.

## 9. Configuración de producción en Render

El despliegue utiliza Docker, un servicio web de Render y PostgreSQL alojado en Supabase.

Las variables de entorno definidas para la plataforma son:

| Variable | Propósito |
|---|---|
| `SPRING_DATASOURCE_URL` | Dirección JDBC de PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base de datos |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base de datos |
| `JWT_SECRETO` | Secreto para la firma de tokens |
| `URL_PUBLICA` | Dirección pública de la aplicación |
| `STRIPE_CLAVE_SECRETA` | Credencial de Stripe |
| `STRIPE_PRECIO_PRO` | Identificador del precio del plan PRO |
| `STRIPE_PRECIO_CREDITOS` | Identificador del paquete de créditos |
| `STRIPE_SECRETO_WEBHOOK` | Secreto de firma del webhook |
| `GEMINI_LLAVE` | Credencial del proveedor de IA |

Las propiedades `STRIPE_URL_API` y `SILLON_IA_OPENAI_URL` permiten utilizar servicios simulados en entornos de prueba.

No se publican los valores de las variables privadas ni credenciales de servicios externos.

## 10. Documentos y archivos de apoyo

| Archivo | Función |
|---|---|
| `SPEC.md` | Especificación de requisitos y reglas de negocio |
| `AGENTS.md` | Reglas de trabajo y uso de asistentes de IA |
| `BITACORA-IA.md` | Registro de las intervenciones de IA, verificaciones y correcciones |
| `secrets.example.properties` | Plantilla de configuración |
| `Dockerfile` | Construcción de la imagen del proyecto |
| `.dockerignore` | Exclusión de archivos durante la construcción |
| `postman/` | Colección y entornos de pruebas |
| `src/test/java/` | Pruebas automatizadas Java |
| `src/main/resources/prompts/` | Prompts utilizados por las funcionalidades de IA |

La carpeta `.github/` contiene los recursos oficiales de evaluación y se conserva sin modificaciones.

## 11. Reflexión técnica: Sillón con 500 salones

Si Sillón atendiera a 500 salones, priorizaría el aislamiento de datos y la consistencia de las reservas para evitar filtraciones y conflictos de agenda entre clientes.

También fortalecería la capacidad de la base de datos, las consultas y el monitoreo, porque un aumento de usuarios simultáneos no debe comprometer la disponibilidad del servicio.

Finalmente, protegería la idempotencia de los webhooks y el control transaccional de créditos y pagos, garantizando que cada operación económica se procese correctamente incluso ante reintentos o fallos de comunicación.
