# Sillón | API para salones y barberías

Sillón es una plataforma SaaS multi-salón para gestionar servicios, estilistas, citas y clientes desde una API REST. Incluye autenticación por roles, pagos de prueba con Stripe y funciones de IA para recordatorios y asistencia.

## Enlaces de producción

- **API en Render:** [https://devsenior-sillon.onrender.com](https://devsenior-sillon.onrender.com)
- **Swagger UI:** [https://devsenior-sillon.onrender.com/swagger-ui.html](https://devsenior-sillon.onrender.com/swagger-ui.html)

## Tecnologías

- Java 25, Spring Boot 4.2.0 y Maven Wrapper.
- Spring Web MVC, Spring Security, JWT y BCrypt.
- Spring Data JPA / Hibernate.
- MySQL para desarrollo local y PostgreSQL (Supabase) en producción.
- Swagger / OpenAPI (springdoc 3.0.1).
- Stripe Java 34.2.0: Checkout, compra de créditos, suscripción mensual y webhooks.
- Proveedores de IA configurables: Gemini y respaldo Claude.
- JUnit, Mockito, Docker y Render.
- Postman para peticiones y pruebas de integración.

## Preparación local

1. Instalar Java 25, MySQL y Git.
2. Clonar el repositorio y abrir la carpeta que contiene `pom.xml`.
3. Crear `secrets.properties` en la raíz a partir de `secrets.example.properties`. Sustituir únicamente allí los valores de ejemplo por valores locales válidos. **No subir secretos al repositorio.**
4. Configurar MySQL local para el usuario y contraseña indicados en la configuración; el valor por defecto de la conexión es `jdbc:mysql://localhost:3306/sillon?createDatabaseIfNotExist=true`.
5. Iniciar la aplicación desde la raíz del proyecto:

   En Windows PowerShell:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

6. Abrir [Swagger local](http://localhost:8080/swagger-ui.html).

> Nota: el proyecto permite configurar la conexión mediante variables de entorno. Las claves Stripe y las de IA deben utilizar entornos de prueba o simuladores al verificar la aplicación.

## Pruebas

Ejecutar las pruebas unitarias y de integración existentes:

```powershell
.\mvnw.cmd test
```

En la última verificación manual reportada, **34 pruebas pasaron sin fallos**. Esto no sustituye la ejecución del calificador automático.

### Postman

- La colección de trabajo se encuentra en `postman/collections/Sillon/` en formato YAML local de Postman.
- En el entorno de producción probado se usa el servidor de Render, con credenciales y JWT almacenados como variables privadas.
- El login devuelve un JWT y el script *Post-response* de la petición puede guardarlo en la variable `token`.
- Las peticiones protegidas usan autorización **Bearer Token** con `{{token}}`.
- Para repetición de pruebas, usar datos de salón y de usuario únicos y evitar pagos reales.

**Pendiente para la entrega:** completar y ejecutar la colección automatizada con las carpetas y escenarios indicados en la guía y preparar los entornos local y producción publicables *sin credenciales*. No se afirma aquí que la colección completa haya pasado el Runner.

## Endpoints comprobados en producción

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/auth/registro` | Registrar salón y dueño |
| POST | `/api/auth/login` | Obtener JWT |
| GET | `/api/salon` | Consultar plan y créditos del salón autenticado |
| POST | `/api/pagos/creditos` | Crear Checkout de compra de créditos |
| POST | `/api/pagos/suscripcion` | Crear Checkout de suscripción mensual |
| POST | `/api/pagos/webhook` | Recibir eventos firmados de Stripe |

Para el resto de operaciones y sus cuerpos de petición, consultar [Swagger](https://devsenior-sillon.onrender.com/swagger-ui.html).

## Prueba manual de Stripe (modo prueba)

1. Registrar un salón y acceder con el dueño.
2. En Swagger, autorizar el JWT, crear un Checkout de créditos o de suscripción y abrir la URL devuelta.
3. En el entorno de prueba de Stripe, completar Checkout con la tarjeta de prueba `4242 4242 4242 4242`, vencimiento futuro y CVC de prueba.
4. Comprobar en Stripe Workbench que la entrega del webhook correspondiente tenga estado HTTP `200`.
5. Consultar `GET /api/salon` para verificar el resultado persistido.

**Evidencia manual obtenida:** un salón nuevo comenzó con 10 créditos; una compra de paquete agregó 200; la suscripción PRO añadió 300 más. Se verificó el resultado `plan: PRO` y `creditosIa: 510` en producción. Son comprobaciones de un caso concreto, no garantía de todos los escenarios de renovación, cancelación o idempotencia.

## Variables de configuración (solo nombres)

- Base de datos: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.
- Servidor: `PORT`.
- Autenticación: `JWT_SECRET`.
- Stripe: `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`, `STRIPE_PRICE_CREDITOS`, `STRIPE_PRICE_PREMIUM`, `STRIPE_URL_EXITO`, `STRIPE_URL_CANCELADO`.
- IA: `GEMINI_LLAVE`, `GEMINI_MODELO`, `SILLON_IA_OPENAI_URL`, `CLAUDE_LLAVE`, `CLAUDE_MODELO`, `CLAUDE_URL`.

Los nombres deben contrastarse con `src/main/resources/application.properties` antes de la entrega. Los valores reales se configuran en el entorno seguro de despliegue o en `secrets.properties` local, nunca aquí.

## Docker y despliegue

El repositorio incluye `Dockerfile` y `.dockerignore`. El servicio está desplegado en Render y utiliza PostgreSQL de Supabase. Para verificar un despliegue, revisar el estado **Live**, abrir Swagger y ejecutar una petición autenticada. Los despliegues anteriores presentaron ocasionalmente fallos de conexión a la base de datos durante el arranque; conviene supervisar también los logs y el Auto-Deploy.

## Material del proyecto y entrega

- `SPEC.md`: especificación y reglas de negocio.
- `AGENTS.md`: normas de trabajo del proyecto.
- `BITACORA-IA.md`: registro de uso de IA.
- `secrets.example.properties`: plantilla sin credenciales reales.
- `src/test/java`: pruebas JUnit/Mockito.
- `postman/`: colección y pruebas Postman.

La guía de evaluación solicita la entrega en el fork del repositorio oficial y **un único Pull Request hacia el repositorio oficial**. Revisar que el calificador automático haya terminado y que no haya secretos en el historial de Git.


## Reflexión sobre el crecimiento de Sillón a 500 salones

Si Sillón llegara a atender a 500 salones de belleza y barberías, consideraría que el principal desafío ya no sería solamente incorporar nuevas funcionalidades, sino garantizar que la plataforma pudiera mantener su estabilidad, seguridad y rendimiento mientras aumenta el número de usuarios y operaciones.

Durante el desarrollo de Sillón, una de mis decisiones más importantes fue implementar una arquitectura multi-salón, en la que cada establecimiento trabaja con sus propios usuarios, clientes, servicios y citas, aunque todos compartan una misma aplicación. Esta separación es una característica fundamental del sistema y debe mantenerse independientemente de su crecimiento.

Por eso, mi primera prioridad sería evaluar la capacidad de la infraestructura y la base de datos actualmente utilizo PostgreSQL en Supabase y Render para el despliegue de la aplicación. Si llegáramos a 500 salones, analizaría el comportamiento de las consultas, los tiempos de respuesta, las conexiones simultáneas y el consumo de recursos. A partir de esas mediciones, decidiría si es necesario optimizar consultas, incorporar índices adicionales o aumentar los recursos disponibles. Mi intención sería evitar inversiones innecesarias y tomar decisiones basadas en el comportamiento real del sistema.

Otro aspecto importante sería la gestión de la concurrencia y la disponibilidad de las citas. Uno de los objetivos principales de Sillón es evitar reservas que se crucen y respetar los horarios de cada establecimiento. Con cientos de salones utilizando la plataforma simultáneamente, tendría que asegurarme de que estas reglas continúen funcionando incluso cuando varios clientes intenten reservar el mismo horario al mismo tiempo. Para ello, reforzaría las pruebas de concurrencia y revisaría el comportamiento de las transacciones de la base de datos.

También prestaría especial atención a la sostenibilidad económica de las funciones de inteligencia artificial. Desde el diseño del proyecto decidí implementar un sistema de créditos porque cada interacción con un proveedor de IA representa un coste para la plataforma. Si Sillón creciera a 500 establecimientos, sería fundamental analizar el consumo de créditos, el coste de las solicitudes y el rendimiento de los proveedores. Esto permitiría ajustar los planes comerciales y mantener un equilibrio entre ofrecer un servicio útil y asegurar que el negocio sea rentable.

En cuanto a los pagos, considero que la integración con Stripe y el procesamiento mediante webhooks proporcionan una base para gestionar las suscripciones y las compras de créditos. Sin embargo, con un mayor volumen de transacciones, daría prioridad a la supervisión de eventos, los mecanismos de recuperación ante fallos y las pruebas de idempotencia. El objetivo sería mantener la consistencia de la información financiera incluso cuando existan interrupciones de comunicación o eventos que lleguen repetidos.

Finalmente, considero que el crecimiento debería ser progresivo y medible**. Antes de ampliar la infraestructura, implementaría herramientas de monitorización que permitieran identificar problemas de rendimiento, errores frecuentes y posibles limitaciones del sistema. También fortalecería las pruebas automatizadas y los procesos de despliegue para reducir el riesgo de introducir errores al publicar nuevas versiones.

**Mi conclusión es que desarrollar Sillón me ha permitido comprender que construir una aplicación funcional es solamente una parte del trabajo de ingeniería de software;** El verdadero reto aparece cuando debemos garantizar que esa aplicación continúe funcionando correctamente a medida que aumentan sus usuarios, sus datos y sus responsabilidades.

Si algún día Sillón alcanzara los 500 salones, mi objetivo no sería simplemente conseguir que soportara esa cantidad de establecimientos, sino que cada uno de ellos pudiera utilizar la plataforma con la misma confianza, seguridad y calidad de servicio que esperaba cuando fue diseñada.



## Autoría y derechos de autor

**© 2026 Duvan Agudelo. Todos los derechos reservados sobre sus aportaciones originales a Sillón.**

El diseño, las decisiones de arquitectura, el código y la documentación originales desarrollados por Duvan Agudelo para Sillón se atribuyen a su autor. No se autoriza su reproducción, distribución, modificación o uso comercial sin autorización previa, salvo los usos permitidos por la ley o por las licencias aplicables.

Este aviso no modifica los derechos de terceros sobre librerías, herramientas, materiales de referencia o componentes preexistentes, ni las condiciones correspondientes al proyecto académico.