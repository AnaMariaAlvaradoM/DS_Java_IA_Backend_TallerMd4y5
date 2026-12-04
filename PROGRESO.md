# Progreso · Sillón

## Fase actual
Fase 3 (sin empezar)

## Hecho
- Fase 0: proyecto base, SPEC, AGENTS, secretos. PR abierto. Nota 0,3
- Fase 1 (compartido, salon, usuario)
- Fase 2 (JWT, seguridad, registro, login, GET /api/salon y PUT /api/salon/configuracion)

## Pendiente de la fase actual
- (ninguna por ahora)

## Decisiones tomadas
- Rol enum con valores DUENO, ESTILISTA, ADMIN (sin tildes)
- ConfiguracionSolicitud record con validaciones jakarta (@NotNull, @Min 15, @Max 60)
- Import com.devsenior.sillon.usuario.Rol agregado en AuthRespuesta, AuthServicio, ServicioJwt, UsuarioPrincipal
- Imports adicionales necesarios para compilar: Usuario y UsuarioRepositorio en AuthServicio; Usuario en UsuarioPrincipal

## Última verificación
mvnw compile: FALLA con 1 error no relacionado a imports/nombres:
  FiltroJwt.java:36 - no se encuentra el metodo loadUserByUsername en UsuarioDetallesServicio (clase vacía).
  No se corrigio porque no es un import ni nombre mal escrito.
