package com.devsenior.salon.common.exeption;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import com.devsenior.salon.ia.exception.CreditosIaInsuficientesException;
import com.devsenior.salon.ia.exception.ProveedorIaNoDisponibleException;
import com.devsenior.salon.ia.exception.RespuestaIaInvalidaException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler
        extends ResponseEntityExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // VALIDACIONES DE DTO CON @Valid

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        String camposInvalidos = exception
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));

        String mensaje = camposInvalidos.isBlank()
                ? "Los datos enviados no son válidos"
                : "Campos inválidos: " + camposInvalidos;

        RespuestaError respuesta =
                new RespuestaError(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        mensaje,
                        LocalDateTime.now());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(respuesta);
    }

    // RESPONSE STATUS EXCEPTION Y ERRORES HTTP DE SPRING

    @Override
    protected ResponseEntity<Object> handleErrorResponseException(
            ErrorResponseException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        HttpStatus estado = HttpStatus.resolve(status.value());

        String nombreError = estado != null
                ? estado.getReasonPhrase()
                : "Error HTTP";

        String mensaje = null;

        if (exception instanceof ResponseStatusException respuestaEstado) {
            mensaje = respuestaEstado.getReason();
        }

        if ((mensaje == null || mensaje.isBlank())
                && exception.getBody() != null) {
            mensaje = exception.getBody().getDetail();
        }

        if (mensaje == null || mensaje.isBlank()) {
            mensaje = nombreError;
        }

        RespuestaError respuesta =
                new RespuestaError(
                        status.value(),
                        nombreError,
                        mensaje,
                        LocalDateTime.now());

        return ResponseEntity
                .status(status)
                .headers(headers)
                .body(respuesta);
    }

    // RECURSO NO ENCONTRADO

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<RespuestaError> manejarNoEncontrado(
            ResourceNotFoundException exception) {

        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                exception.getMessage());
    }

    // CORREO DUPLICADO

    @ExceptionHandler(EmailDuplicadoException.class)
    public ResponseEntity<RespuestaError> manejarEmailDuplicado(
            EmailDuplicadoException exception) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                exception.getMessage());
    }

    // CREDITOS DE IA INSUFICIENTES

    @ExceptionHandler(CreditosIaInsuficientesException.class)
    public ResponseEntity<RespuestaError> manejarCreditosInsuficientes(
            CreditosIaInsuficientesException exception) {

        return construirRespuesta(
                HttpStatus.PAYMENT_REQUIRED,
                exception.getMessage());
    }

    // INTEGRIDAD DE BASE DE DATOS

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<RespuestaError> manejarIntegridad(
            DataIntegrityViolationException exception) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "La operación entra en conflicto con datos existentes");
    }

    // AUTENTICACION

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<RespuestaError> manejarAutenticacion(
            AuthenticationException exception) {

        return construirRespuesta(
                HttpStatus.UNAUTHORIZED,
                "Credenciales inválidas");
    }

    // ACCESO DENEGADO

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<RespuestaError> manejarAccesoDenegado(
            AccessDeniedException exception) {

        return construirRespuesta(
                HttpStatus.FORBIDDEN,
                "No tiene permiso para realizar esta operación");
    }

    // ARGUMENTOS INVALIDOS

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<RespuestaError> manejarArgumentoInvalido(
            IllegalArgumentException exception) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                exception.getMessage());
    }

    // CONFLICTOS DE NEGOCIO

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<RespuestaError> manejarConflicto(
            IllegalStateException exception) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                exception.getMessage());
    }

    // RESPUESTA DE IA INVALIDA

    @ExceptionHandler(RespuestaIaInvalidaException.class)
    public ResponseEntity<RespuestaError> manejarRespuestaIaInvalida(
            RespuestaIaInvalidaException exception) {

        return construirRespuesta(
                HttpStatus.BAD_GATEWAY,
                exception.getMessage());
    }

    // PROVEEDOR DE IA NO DISPONIBLE

    @ExceptionHandler(ProveedorIaNoDisponibleException.class)
    public ResponseEntity<RespuestaError> manejarProveedorIaNoDisponible(
            ProveedorIaNoDisponibleException exception) {

        return construirRespuesta(
                HttpStatus.SERVICE_UNAVAILABLE,
                exception.getMessage());
    }

    // ERRORES GENERALES

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespuestaError> manejarGeneral(
            Exception exception) {

        log.error(
                "Error no controlado al procesar la petición",
                exception);

        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno. Intente de nuevo");
    }

    // CONSTRUCTOR DE RESPUESTAS

    private ResponseEntity<RespuestaError> construirRespuesta(
            HttpStatus estado,
            String mensaje) {

        String mensajeSeguro =
                mensaje == null || mensaje.isBlank()
                        ? estado.getReasonPhrase()
                        : mensaje;

        RespuestaError respuesta =
                new RespuestaError(
                        estado.value(),
                        estado.getReasonPhrase(),
                        mensajeSeguro,
                        LocalDateTime.now());

        return ResponseEntity
                .status(estado)
                .body(respuesta);
    }
}
