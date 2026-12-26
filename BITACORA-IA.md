# Bitácora de IA · Sillón

Registro de los usos importantes de IA en el proyecto. Las filas marcadas con _Pendiente_ las completa el autor.

| # | Fase | Herramienta y modo | Para qué la usé | Qué revisé | Qué rechacé o corregí |
|---|---|---|---|---|---|
| 1 | 0 | Claude Code · agente | Revisar el equipo, instalar el JDK 17 y configurar `JAVA_HOME` | Ejecuté `java -version` con `JAVA_HOME` y salió la versión 17.0.21.1 | La IA me dio un comando de PowerShell y falló porque mi terminal era CMD; usé la versión para CMD |
| 2 | 0 | Claude Code · agente | Ubicar el proyecto en la raíz, completar las dependencias del `pom.xml`, crear el fork y conectarlo | Miré los drivers en el `pom.xml`: MySQL para mi computador y PostgreSQL para producción | En Spring Initializr quedó elegido el driver de SQL Server por error; se cambió por el de MySQL, porque cada driver solo habla con su propia base de datos |
| 3 | 0 | Claude Code · agente | Crear `application.properties`, `secrets.example.properties` y `.cursorignore`, y ejecutar el test contra MySQL | Miré que mi contraseña de MySQL no está en `application.properties`; la escribí en `secrets.properties` | Pedí mover el proyecto de OneDrive a `C:\dev\sillon`, porque mi contraseña se podía subir a la nube |
| 4 | 0 | Claude Code · agente | Redactar el borrador de `AGENTS.md` | Revisé las cinco reglas de la sección "Forma de trabajar" y estoy de acuerdo con ellas | Nada en esa sección |
| 5 | 0 | Claude Code · agente, como entrevistador | Responder siete preguntas sobre el negocio y armar `SPEC.md` con mis respuestas y las reglas de la guía | Repasé las reglas de negocio una por una y las expliqué con mis palabras; comparé los casos de los estados con mis respuestas | Yo había dicho que Mateo confirmaba la cita; se corrigió porque, según la guía, la confirma el dueño |
| 6 | 1 | Claude Code · agente | Presentar el plan de la Fase 1 y, con mi aprobación, escribir errores, reloj, salón, slug y usuarios con sus pruebas | Aprobé el plan antes de que se escribiera el código. Revisé partes de `GeneradorSlug`, `Salon` y `ManejadorErrores`: seguí el caso del slug repetido, vi que todo salón empieza en GRATIS y que un dato de otro salón debe responder 404 | Nada; aprobé el plan y el código sin cambios |
