package com.devsenior.sillon.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.ErrorRespuesta;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/** Respuestas 401 y 403 de Spring Security con el formato único de error. */
@Component
public class ErroresSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final Clock reloj;

    public ErroresSeguridad(ObjectMapper objectMapper, Clock reloj) {
        this.objectMapper = objectMapper;
        this.reloj = reloj;
    }

    /** No hay sesión: falta el token o no es válido. */
    @Override
    public void commence(HttpServletRequest peticion, HttpServletResponse respuesta, AuthenticationException ex)
            throws IOException {
        escribir(respuesta, HttpStatus.UNAUTHORIZED, "Inicie sesión: el token falta o no es válido");
    }

    /** Hay sesión, pero el rol no tiene permiso. */
    @Override
    public void handle(HttpServletRequest peticion, HttpServletResponse respuesta, AccessDeniedException ex)
            throws IOException {
        escribir(respuesta, HttpStatus.FORBIDDEN, "Su rol no tiene permiso para esta acción");
    }

    private void escribir(HttpServletResponse respuesta, HttpStatus estado, String mensaje) throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.getWriter().write(objectMapper.writeValueAsString(ErrorRespuesta.de(estado, mensaje, reloj)));
    }
}
