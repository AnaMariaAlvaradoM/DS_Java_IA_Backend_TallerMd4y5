package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.compartido.excepcion.RespuestaError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

/**
 * Emite respuestas 401 y 403 de Spring Security en el formato único de error.
 */
@Component
public class ManejadorErroresSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final Clock reloj;

    public ManejadorErroresSeguridad(ObjectMapper objectMapper, Clock reloj) {
        this.objectMapper = objectMapper;
        this.reloj = reloj;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        escribirError(response, HttpStatus.UNAUTHORIZED, "No estás autenticado o el token es inválido.");
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        escribirError(response, HttpStatus.FORBIDDEN, "No tienes permisos para acceder a este recurso.");
    }

    private void escribirError(HttpServletResponse response, HttpStatus estado, String mensaje) throws IOException {
        RespuestaError cuerpo = RespuestaError.de(estado, mensaje, reloj);
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), cuerpo);
    }
}
