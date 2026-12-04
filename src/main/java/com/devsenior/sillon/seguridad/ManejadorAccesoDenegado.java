package com.devsenior.sillon.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Respuesta JSON 403 uniforme cuando el rol autenticado no tiene permiso sobre la ruta.
 */
@Component
public class ManejadorAccesoDenegado implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ManejadorAccesoDenegado(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        PuntoEntradaAutenticacion.escribirError(
                response,
                HttpStatus.FORBIDDEN,
                "No tienes permisos para realizar esta operación",
                objectMapper,
                clock
        );
    }
}
