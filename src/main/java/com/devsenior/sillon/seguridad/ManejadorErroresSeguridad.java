package com.devsenior.sillon.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.devsenior.sillon.compartido.RespuestaError;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class ManejadorErroresSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final Clock reloj;

    public ManejadorErroresSeguridad(ObjectMapper objectMapper, Clock reloj) {
        this.objectMapper = objectMapper;
        this.reloj = reloj;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        escribir(response, 401, "No autenticado o token inválido");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        escribir(response, 403, "No tienes permiso para realizar esta acción");
    }

    private void escribir(HttpServletResponse response, int codigo, String mensaje) throws IOException {
        HttpStatus estado = HttpStatus.resolve(codigo);
        if (estado == null) {
            estado = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        LocalDateTime fecha = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        RespuestaError cuerpo = new RespuestaError(codigo, estado.getReasonPhrase(), mensaje, fecha);

        response.setStatus(codigo);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}
