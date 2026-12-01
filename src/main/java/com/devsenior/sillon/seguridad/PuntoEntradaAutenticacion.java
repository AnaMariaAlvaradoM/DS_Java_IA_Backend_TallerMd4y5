package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.compartido.dto.ErrorRespuesta;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Respuesta JSON 401 uniforme cuando una ruta protegida se invoca sin autenticación válida.
 */
@Component
public class PuntoEntradaAutenticacion implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public PuntoEntradaAutenticacion(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        escribirError(
                response,
                HttpStatus.UNAUTHORIZED,
                "Autenticación requerida o token inválido",
                objectMapper,
                clock
        );
    }

    static void escribirError(
            HttpServletResponse response,
            HttpStatus estado,
            String mensaje,
            ObjectMapper objectMapper,
            Clock clock
    ) throws IOException {
        ErrorRespuesta error = new ErrorRespuesta(
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        );
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
