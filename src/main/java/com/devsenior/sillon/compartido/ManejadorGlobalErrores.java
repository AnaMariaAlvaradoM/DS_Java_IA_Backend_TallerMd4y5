package com.devsenior.sillon.compartido;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ManejadorGlobalErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    private final Clock reloj;

    public ManejadorGlobalErrores(Clock reloj) {
        this.reloj = reloj;
    }

    @ExceptionHandler(SillonException.class)
    public ResponseEntity<RespuestaError> manejarSillon(SillonException ex) {
        return respuesta(ex.getCodigo(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaError> manejarValidacion(MethodArgumentNotValidException ex) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return respuesta(400, mensaje.isBlank() ? "Datos inválidos" : mensaje);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<RespuestaError> manejarRestricciones(ConstraintViolationException ex) {
        String mensaje = ex.getConstraintViolations().stream()
                .map(violacion -> violacion.getPropertyPath() + ": " + violacion.getMessage())
                .collect(Collectors.joining("; "));
        return respuesta(400, mensaje.isBlank() ? "Datos inválidos" : mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespuestaError> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return respuesta(400, "El cuerpo de la solicitud no es un JSON válido");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<RespuestaError> manejarParametroFaltante(MissingServletRequestParameterException ex) {
        return respuesta(400, "Falta el parámetro obligatorio: " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<RespuestaError> manejarTipoInvalido(MethodArgumentTypeMismatchException ex) {
        return respuesta(400, "El parámetro '" + ex.getName() + "' tiene un formato inválido");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<RespuestaError> manejarRutaNoEncontrada(NoResourceFoundException ex) {
        return respuesta(404, "No se encontró el recurso solicitado");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespuestaError> manejarErrorNoControlado(Exception ex) {
        log.error("Error no controlado", ex);
        return respuesta(500, "Ocurrió un error interno en el servidor");
    }

    private ResponseEntity<RespuestaError> respuesta(int codigo, String mensaje) {
        HttpStatus estado = HttpStatus.resolve(codigo);
        if (estado == null) {
            estado = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        LocalDateTime fecha = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        RespuestaError cuerpo = new RespuestaError(codigo, estado.getReasonPhrase(), mensaje, fecha);
        return ResponseEntity.status(estado).body(cuerpo);
    }
}